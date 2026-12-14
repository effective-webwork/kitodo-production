/*
 * (c) Kitodo. Key to digital objects e. V. <contact@kitodo.org>
 *
 * This file is part of the Kitodo project.
 *
 * It is licensed under GNU General Public License version 3 or later.
 *
 * For the full copyright and license information, please read the
 * GPL3-License.txt file that was distributed with this source code.
 */

package org.kitodo.production.services.workflow;

import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.kitodo.data.database.beans.Comment;
import org.kitodo.data.database.beans.Task;
import org.kitodo.data.database.beans.User;
import org.kitodo.data.database.enums.CommentType;
import org.kitodo.data.database.enums.TaskEditType;
import org.kitodo.data.database.enums.TaskStatus;
import org.kitodo.data.database.exceptions.DAOException;
import org.kitodo.exceptions.FileStructureValidationException;
import org.kitodo.exceptions.TaskActionException;
import org.kitodo.production.services.ServiceManager;
import org.kitodo.production.services.data.TaskService;
import org.xml.sax.SAXException;

/**
 * This service class provides methods to interact with process tasks. The methods are called by the ActiveMQ
 * 'TaskActionProcessor' and will also be used by the upcoming Kitodo.Production REST interface in the future.
 */
public class TaskActionService {

    private static volatile TaskActionService instance = null;
    private final TaskService taskService = ServiceManager.getTaskService();
    private final WorkflowControllerService workflowControllerService = new WorkflowControllerService();

    /**
     * Return singleton variable of type TaskActionService.
     *
     * @return unique instance of TaskActionService
     */
    public static TaskActionService getInstance() {
        TaskActionService localReference = instance;
        if (Objects.isNull(localReference)) {
            synchronized (TaskActionService.class) {
                localReference = instance;
                if (Objects.isNull(localReference)) {
                    localReference = new TaskActionService();
                    instance = localReference;
                }
            }
        }
        return localReference;
    }

    /**
     * Assign the given task to the current user and optionally adds a comment to the task.
     *
     * @param task Task to assign to the current user
     * @param commentString optional String containing a comment to add to the task
     * @throws DAOException when saving the updated task or the comment fails
     * @throws TaskActionException when the given task does not have the TaskStatus 'OPEN'
     */
    public void assignTask(Task task, String commentString) throws DAOException, TaskActionException {
        if (!TaskStatus.OPEN.equals(task.getProcessingStatus())) {
            throw new TaskActionException("Status of task is not OPEN.");
        }
        Comment comment = null;
        if (Objects.nonNull(commentString)) {
            comment = buildComment(task, commentString);
        }
        task.setProcessingStatus(TaskStatus.INWORK);
        task.setEditType(TaskEditType.QUEUE);
        task.setProcessingTime(new Date());
        User currentUser = ServiceManager.getUserService().getCurrentUser();
        taskService.replaceProcessingUser(task, currentUser);
        task.setProcessingBegin(new Date());
        taskService.save(task);
        if (Objects.nonNull(comment)) {
            ServiceManager.getCommentService().save(comment);
        }
    }

    /**
     * Trigger a 'correction workflow' to report a problem by adding a correction comment to the current task.
     * If a 'correctionTaskId' is given, the workflow of the corresponding process is reset to the correction task and
     * the current task is set to 'LOCKED'. All tasks between 'correction task' and 'current task' are reset
     * to the TaskStatus 'LOCKED'.
     *
     * @param currentTask the current task
     * @param commentString the comment to be added to the current task
     * @param correctionTaskId optional ID of the correction task
     * @throws TaskActionException when either the current task is not in status 'INWORK', no comment string is given or
     *                             if no task with ID 'correctionTaskId' could be found
     * @throws DAOException when saving the task status or comment fails
     */
    public void reportProblem(Task currentTask, String commentString, Integer correctionTaskId) throws TaskActionException, DAOException {
        if (!TaskStatus.INWORK.equals(currentTask.getProcessingStatus())) {
            throw new TaskActionException("Status of task is not INWORK.");
        }
        if (Objects.isNull(commentString)) {
            throw new TaskActionException("Message field of task action ERROR_OPEN is required.");
        }
        Comment comment = buildComment(currentTask, commentString);
        if (Objects.nonNull(correctionTaskId)) {
            Task correctionTask = taskService.getById(correctionTaskId);
            if (Objects.isNull(correctionTask)) {
                throw new TaskActionException("Correction task with id " + correctionTaskId + " not found.");
            }
            comment.setCorrectionTask(correctionTask);
        }
        comment.setType(CommentType.ERROR);
        workflowControllerService.reportProblem(comment, TaskEditType.QUEUE);
        ServiceManager.getCommentService().save(comment);
    }

    /**
     * Resolves a problem by updating the task status of the current task and saving any comments.
     * If not correctionTaskId is given, the workflow of the corresponding task stays at the current task.
     *
     * @param currentTask current task reset to 'OPEN'
     * @param commentString optional String to add as a comment to the current task
     * @param correctionTaskId optional ID of the correction task
     * @throws DAOException when saving task or marking problem as corrected fails
     * @throws IOException when marking problem as corrected fails
     * @throws SAXException when marking problem as corrected fails
     * @throws FileStructureValidationException when marking problem as corrected fails
     * @throws TaskActionException when either no 'correctionTaskId' is given and the current task does not have the TaskStatus 'INWORK',
     *                             or when a 'correctionTaskId' is indeed given but the current task does not have the TaskStatus 'LOCKED'
     */
    public void resolveProblem(Task currentTask, String commentString, Integer correctionTaskId) throws DAOException,
            IOException, SAXException, FileStructureValidationException, TaskActionException {
        if ((Objects.isNull(correctionTaskId) && !TaskStatus.INWORK.equals(currentTask.getProcessingStatus()))
                || (Objects.nonNull(correctionTaskId) && !TaskStatus.LOCKED.equals(currentTask.getProcessingStatus()))) {
            throw new TaskActionException(
                    "Status of task is not INWORK if there is a no corrected task ID or LOCKED if there is a corrected task ID.");
        }
        Comment comment = null;
        if (Objects.nonNull(commentString)) {
            comment = buildComment(currentTask, commentString);
        }
        currentTask.setProcessingStatus(TaskStatus.OPEN);
        currentTask.setEditType(TaskEditType.QUEUE);
        currentTask.setProcessingBegin(null);
        currentTask.setProcessingTime(null);
        User currentUser = ServiceManager.getUserService().getCurrentUser();
        taskService.replaceProcessingUser(currentTask, currentUser);
        taskService.save(currentTask);

        if (Objects.nonNull(correctionTaskId)) {
            markErrorCommentAsCorrected(currentTask, correctionTaskId);
        } else {
            markErrorCommentAsCorrected(currentTask);
        }
        if (Objects.nonNull(comment)) {
            ServiceManager.getCommentService().save(comment);
        }
    }

    /**
     * Close given task and optionally add a comment.
     *
     * @param task Task to close
     * @param commentString optional String to add as a comment to the task
     * @throws DAOException when saving the task status or comment fails
     * @throws IOException when closing the task fails
     * @throws FileStructureValidationException when closing the task fails
     * @throws SAXException when closing the task fails
     */
    public void closeTask(Task task, String commentString) throws DAOException, IOException, FileStructureValidationException,
            SAXException {
        Comment comment = null;
        if (Objects.nonNull(commentString)) {
            comment = buildComment(task, commentString);
        }
        workflowControllerService.closeTaskByUser(task);
        if (Objects.nonNull(comment)) {
            ServiceManager.getCommentService().save(comment);
        }
    }

    /**
     * Add a comment to the given task.
     *
     * @param task Task to add comment to
     * @param commentString String to add as a comment to the task
     * @throws TaskActionException when the comment string is null
     * @throws DAOException when saving the comment fails
     */
    public void addComment(Task task, String commentString) throws TaskActionException, DAOException {
        if (Objects.isNull(commentString)) {
            throw new TaskActionException("Message field of task action COMMENT is required.");
        }
        Comment comment = buildComment(task, commentString);
        ServiceManager.getCommentService().save(comment);
    }

    private void markErrorCommentAsCorrected(Task currentTask) throws DAOException, IOException, SAXException,
            FileStructureValidationException {
        markErrorCommentAsCorrected(currentTask, null);
    }

    private void markErrorCommentAsCorrected(Task currentTask, Integer correctionTaskId)
            throws DAOException, IOException, SAXException, FileStructureValidationException {
        List<Comment> comments = ServiceManager.getCommentService().getAllCommentsByTask(currentTask);
        Optional<Comment> optionalComment;
        optionalComment = comments.stream().filter(currentTaskComment -> CommentType.ERROR.equals(
                currentTaskComment.getType()) && !currentTaskComment.isCorrected() && isEqualCorrectionTask(
                correctionTaskId, currentTaskComment.getCorrectionTask())).findFirst();
        if (optionalComment.isPresent()) {
            workflowControllerService.solveProblem(optionalComment.get(), TaskEditType.QUEUE);
        }
    }

    private static boolean isEqualCorrectionTask(Integer correctionTaskId, Task correctionTask) {
        return (Objects.isNull(correctionTaskId)
                && Objects.isNull(correctionTask))
                || (Objects.nonNull(correctionTaskId)
                && Objects.nonNull(correctionTask)
                && correctionTaskId.equals(correctionTask.getId()));
    }

    private static Comment buildComment(Task currentTask, String message) {
        Comment comment = new Comment();
        comment.setProcess(currentTask.getProcess());
        comment.setAuthor(ServiceManager.getUserService().getCurrentUser());
        comment.setMessage(message);
        comment.setCreationDate(new Date());
        comment.setType(CommentType.INFO);
        comment.setCurrentTask(currentTask);
        return comment;
    }
}
