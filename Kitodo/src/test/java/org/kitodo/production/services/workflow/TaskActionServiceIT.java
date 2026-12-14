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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kitodo.MockDatabase;
import org.kitodo.SecurityTestUtils;
import org.kitodo.data.database.beans.Comment;
import org.kitodo.data.database.beans.Task;
import org.kitodo.data.database.enums.CommentType;
import org.kitodo.data.database.enums.TaskStatus;
import org.kitodo.data.database.exceptions.DAOException;
import org.kitodo.exceptions.TaskActionException;
import org.kitodo.production.services.ServiceManager;

import java.util.List;

public class TaskActionServiceIT {

    private static final String ERROR_COMMENT = "There was a problem";
    private static final String TEST_COMMENT = "Test comment";

    @BeforeEach
    public void setupDatabase() throws Exception {
        MockDatabase.startNode();
        MockDatabase.insertProcessesForWorkflowFull();
        SecurityTestUtils.addUserDataToSecurityContext(ServiceManager.getUserService().getById(2), 1);
    }

    @AfterEach
    public void cleanDatabase() throws Exception {
        MockDatabase.stopNode();
        MockDatabase.cleanDatabase();
        SecurityTestUtils.cleanSecurityContext();
    }

    /**
     * Verifies that assigning a task to a user works correctly changes the task status accordingly.
     *
     * @throws Exception loading or saving test data fails
     */
    @Test
    public void shouldAssignTask() throws Exception {
        Task task = ServiceManager.getTaskService().getById(9);
        assertEquals(TaskStatus.OPEN, task.getProcessingStatus(), "Task should be 'OPEN'");
        ServiceManager.getTaskActionService().assignTask(task, null);
        // reload task to get updated status from database
        task = ServiceManager.getTaskService().getById(9);
        assertEquals(TaskStatus.INWORK, task.getProcessingStatus(), "Task should be 'INWORK'");
    }

    /**
     * Verifies that trying to assign a user to a task that is already 'INWORK'.
     *
     * @throws Exception loading or saving test data fails
     */
    @Test
    public void shouldFailToAssignTask() throws Exception {
        Task task = ServiceManager.getTaskService().getById(3);
        assertEquals(TaskStatus.INWORK, task.getProcessingStatus(), "Task should be 'INWORK'");
        assertThrows(TaskActionException.class, () -> ServiceManager.getTaskActionService().assignTask(task, null),
                "Expected 'TaskActionException' when trying to assign task that is already 'INWORK'");
    }

    /**
     * Verifies that reporting a problem for a task currently being worked on works correctly, changes
     * the task status accordingly and correctly adds an optional comment to the task
     *
     * @throws Exception loading or saving test data fails
     */
    @Test
    public void shouldReportProblem() throws Exception {
        Task task = ServiceManager.getTaskService().getById(8);
        // check task status and comments before reporting a problem
        assertEquals(TaskStatus.INWORK, task.getProcessingStatus(), "Task should be 'INWORK'");
        assertEquals(0, ServiceManager.getCommentService().getAllCommentsByTask(task).size(),
                "Task should not have comments before reporting a problem");
        ServiceManager.getTaskActionService().reportProblem(task, ERROR_COMMENT, 6);
        // reload task to get updated task and project objects
        task = ServiceManager.getTaskService().getById(8);
        // check task status and comments after reporting a problem
        assertEquals(TaskStatus.LOCKED, task.getProcessingStatus(), "Task should be 'LOCKED' after reporting a problem");
        List<Comment> comments = ServiceManager.getCommentService().getAllCommentsByTask(task);
        assertEquals(1, comments.size(), "Task should have one comment after reporting a problem");
        Comment firstComment = comments.getFirst();
        assertEquals(ERROR_COMMENT, firstComment.getMessage(), "Wrong comment message after reporting problem");
        assertEquals(CommentType.ERROR, firstComment.getType(), "Wrong comment type after reporting problem");
    }

    /**
     * Verifies that trying to report a problem fails if either the current task has any other status than 'INWORK',
     * no error message is provided or an invalid ID for the correction task is given.
     *
     * @throws Exception loading or saving test data fails
     */
    @Test
    public void shouldFailToReportProblem() throws Exception {
        Task taskInWork = ServiceManager.getTaskService().getById(8);
        assertEquals(TaskStatus.INWORK, taskInWork.getProcessingStatus(), "Task should be 'INWORK'");
        Task openTask = ServiceManager.getTaskService().getById(9);
        assertEquals(TaskStatus.OPEN, openTask.getProcessingStatus(), "Task should be 'OPEN'");
        // starting correction workflow from an open task should fail
        assertThrows(TaskActionException.class, () -> ServiceManager.getTaskActionService().reportProblem(openTask,
                ERROR_COMMENT, 1), "Expected TaskActionException when trying to report problem for task that is not in work");
        // starting correction workflow without a comment should fail
        assertThrows(TaskActionException.class, () -> ServiceManager.getTaskActionService().reportProblem(taskInWork,
                null, 1), "Expected TaskActionException when trying to report problem without error message");
        // starting correction workflow with an invalid correction task ID should fail
        assertThrows(DAOException.class, () -> ServiceManager.getTaskActionService().reportProblem(taskInWork,
                ERROR_COMMENT, Integer.MAX_VALUE), "Expected DAOExeption when trying to load task with invalid ID");
    }

    /**
     * Verifies that resolving a problem with a correction task works correctly: the current task is reset to 'OPEN',
     * the correction task is closed and the error comment is marked as corrected.
     *
     * @throws Exception loading or saving test data fails
     */
    @Test
    public void shouldResolveProblemWithCorrectionTask() throws Exception {
        Task currentTask = ServiceManager.getTaskService().getById(8);
        Task correctionTask = ServiceManager.getTaskService().getById(6);
        assertEquals(TaskStatus.INWORK, currentTask.getProcessingStatus(), "Current task should be 'INWORK'");
        // report problem first to create a locked task and an open error comment
        ServiceManager.getTaskActionService().reportProblem(currentTask, ERROR_COMMENT, correctionTask.getId());
        // reload tasks to get updated status from database
        currentTask = ServiceManager.getTaskService().getById(8);
        correctionTask = ServiceManager.getTaskService().getById(6);
        assertEquals(TaskStatus.LOCKED, currentTask.getProcessingStatus(),
                "Current task should be 'LOCKED' after reporting a problem");
        assertEquals(TaskStatus.OPEN, correctionTask.getProcessingStatus(),
                "Correction task should be 'OPEN' after reporting a problem");
        ServiceManager.getTaskActionService().resolveProblem(currentTask, null, correctionTask.getId());
        // reload tasks to get updated status from database
        currentTask = ServiceManager.getTaskService().getById(8);
        correctionTask = ServiceManager.getTaskService().getById(6);
        // check task status and comments after resolving the problem
        assertEquals(TaskStatus.OPEN, currentTask.getProcessingStatus(),
                "Current task should be 'OPEN' after resolving the problem");
        assertEquals(TaskStatus.DONE, correctionTask.getProcessingStatus(),
                "Correction task should be 'DONE' after resolving the problem");
        List<Comment> comments = ServiceManager.getCommentService().getAllCommentsByTask(currentTask);
        assertEquals(1, comments.size(), "Current task should have one comment after resolving the problem");
        Comment firstComment = comments.getFirst();
        assertEquals(CommentType.ERROR, firstComment.getType(), "Wrong comment type after resolving the problem");
        assertTrue(firstComment.isCorrected(), "Error comment should be marked as corrected after resolving the problem");
    }

    /**
     * Verifies that resolving a problem without a correction task works correctly: the current task is reset to 'OPEN'
     * and the error comment is marked as corrected.
     *
     * @throws Exception loading or saving test data fails
     */
    @Test
    public void shouldResolveProblemWithoutCorrectionTask() throws Exception {
        Task currentTask = ServiceManager.getTaskService().getById(8);
        assertEquals(TaskStatus.INWORK, currentTask.getProcessingStatus(), "Current task should be 'INWORK'");
        // report problem first to create an open error comment without correction task
        ServiceManager.getTaskActionService().reportProblem(currentTask, ERROR_COMMENT, null);
        // reload task to get updated status from database
        currentTask = ServiceManager.getTaskService().getById(8);
        assertEquals(TaskStatus.INWORK, currentTask.getProcessingStatus(),
                "Current task should still be 'INWORK' after reporting a problem without correction task");
        ServiceManager.getTaskActionService().resolveProblem(currentTask, null, null);
        // reload task to get updated status from database
        currentTask = ServiceManager.getTaskService().getById(8);
        // check task status and comments after resolving the problem
        assertEquals(TaskStatus.OPEN, currentTask.getProcessingStatus(),
                "Current task should be 'OPEN' after resolving the problem");
        List<Comment> comments = ServiceManager.getCommentService().getAllCommentsByTask(currentTask);
        assertEquals(1, comments.size(), "Current task should have one comment after resolving the problem");
        Comment firstComment = comments.getFirst();
        assertEquals(CommentType.ERROR, firstComment.getType(), "Wrong comment type after resolving the problem");
        assertTrue(firstComment.isCorrected(), "Error comment should be marked as corrected after resolving the problem");
    }

    /**
     * Verifies that adding a comment to a task works correctly.
     *
     * @throws Exception loading or saving test data fails
     */
    @Test
    public void shouldAddComment() throws Exception {
        Task task = ServiceManager.getTaskService().getById(9);
        // check task status and comments before adding a comment
        assertEquals(TaskStatus.OPEN, task.getProcessingStatus(), "Task should be 'OPEN'");
        assertEquals(0, ServiceManager.getCommentService().getAllCommentsByTask(task).size(),
                "Task should not have comments before reporting a problem");
        assertFalse(task.getProcess().hasComments(), "Task process should not have comments before test");
        ServiceManager.getTaskActionService().addComment(task, TEST_COMMENT);
        // reload task to get updated process object with comments
        task = ServiceManager.getTaskService().getById(9);
        // check task status and comments before adding a comment
        assertTrue(task.getProcess().hasComments(), "Task process should have comments after test");
        List<Comment> comments = ServiceManager.getCommentService().getAllCommentsByTask(task);
        assertEquals(1, comments.size(), "Task should have one comment after adding comment");
        Comment firstComment = comments.getFirst();
        assertEquals(TEST_COMMENT, firstComment.getMessage(), "Wrong comment message after adding comment");
        assertEquals(CommentType.INFO, firstComment.getType(), "Wrong comment type after adding comment");
    }

    /**
     * Verifies that adding a comment to a task fails when no comment message is provided.
     *
     * @throws Exception loading or saving test data fails
     */
    @Test
    public void shouldFailToAddComment() throws Exception {
        Task task = ServiceManager.getTaskService().getById(9);
        assertThrows(TaskActionException.class, () -> ServiceManager.getTaskActionService().addComment(task, null),
                "Expected 'TaskActionException' when trying to call 'addComment' with 'null'");
    }

    /**
     * Verifies that closing a task works correctly.
     *
     * @throws Exception loading or saving test data fails
     */
    @Test
    public void shouldCloseTask() throws Exception {
        Task task = ServiceManager.getTaskService().getById(9);
        // check task status and comments before closing the task
        assertEquals(TaskStatus.OPEN, task.getProcessingStatus(), "Task should be 'OPEN'");
        assertEquals(0, ServiceManager.getCommentService().getAllCommentsByTask(task).size(),
                "Task should not have comments before being closed with a comment");
        ServiceManager.getTaskActionService().closeTask(task, TEST_COMMENT);
        // reload task to get updated process object with comments
        task = ServiceManager.getTaskService().getById(9);
        assertEquals(TaskStatus.DONE, task.getProcessingStatus(), "Task should be 'DONE'");
        // check task status and comments after closing the task
        List<Comment> comments = ServiceManager.getCommentService().getAllCommentsByTask(task);
        assertEquals(1, comments.size(), "Task should have one comment after being closed");
        Comment firstComment = comments.getFirst();
        assertEquals(TEST_COMMENT, firstComment.getMessage(), "Wrong comment after closing task with a comment");
        assertEquals(CommentType.INFO, firstComment.getType(), "Wrong comment type after closing task with a comment");
    }
}
