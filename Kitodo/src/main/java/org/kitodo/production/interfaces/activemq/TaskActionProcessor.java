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

package org.kitodo.production.interfaces.activemq;

import java.io.IOException;
import java.util.Objects;

import jakarta.jms.JMSException;

import org.kitodo.config.ConfigCore;
import org.kitodo.config.enums.ParameterCore;
import org.kitodo.data.database.beans.Task;
import org.kitodo.data.database.exceptions.DAOException;
import org.kitodo.exceptions.FileStructureValidationException;
import org.kitodo.exceptions.ProcessorException;
import org.kitodo.exceptions.TaskActionException;
import org.kitodo.production.services.ServiceManager;
import org.kitodo.production.services.data.TaskService;
import org.kitodo.production.services.workflow.TaskActionService;
import org.xml.sax.SAXException;

/**
 * This is a web service interface to modify task status.
 */
public class TaskActionProcessor extends ActiveMQProcessor {

    public static final String KEY_CORRECTION_TASK_ID = "correctionTaskId";
    public static final String KEY_MESSAGE = "message";
    public static final String KEY_TASK_ACTION = "action";
    public static final String KEY_TASK_ID = "id";
    private final TaskService taskService = ServiceManager.getTaskService();
    private final TaskActionService taskActionService = ServiceManager.getTaskActionService();

    /**
     * The default constructor looks up the queue name to use in kitodo_config.properties. If that is not configured and
     * “null” is passed to the super constructor, this will prevent ActiveMQDirector.registerListeners() from starting
     * this service.
     */
    public TaskActionProcessor() {
        super(ConfigCore.getOptionalString(ParameterCore.ACTIVE_MQ_TASK_ACTION_QUEUE).orElse(null));
    }

    /**
     * This is the main routine processing incoming messages. It gets the task id and the task action for processing.
     * Every action has its own behavior so please read the comment on the action for more information.
     *
     * @param mapMessageObjectReader
     *         the incoming message
     */
    @Override
    protected void process(MapMessageObjectReader mapMessageObjectReader) throws ProcessorException, JMSException {
        Integer taskId = mapMessageObjectReader.getMandatoryInteger(KEY_TASK_ID);
        String taskActionField = mapMessageObjectReader.getMandatoryString(KEY_TASK_ACTION);
        TaskAction taskAction;
        try {
            taskAction = TaskAction.valueOf(mapMessageObjectReader.getMandatoryString(KEY_TASK_ACTION));
        } catch (IllegalArgumentException e) {
            throw new ProcessorException("Unknown task action " + taskActionField);
        }

        try {
            Task currentTask = taskService.getById(taskId);
            if (Objects.isNull(currentTask)) {
                throw new ProcessorException("Task with id " + taskId + " not found.");
            }
            processAction(mapMessageObjectReader, taskAction, currentTask);
        } catch (DAOException | IOException | SAXException | FileStructureValidationException e) {
            throw new ProcessorException(e);
        }
    }

    private void processAction(MapMessageObjectReader mapMessageObjectReader, TaskAction taskAction, Task currentTask)
            throws JMSException, ProcessorException, DAOException, IOException, SAXException, FileStructureValidationException {
        String message = mapMessageObjectReader.hasField(KEY_MESSAGE) ? mapMessageObjectReader.getMandatoryString(KEY_MESSAGE) : null;
        Integer correctionTaskId = mapMessageObjectReader.hasField(KEY_CORRECTION_TASK_ID)
                ? mapMessageObjectReader.getMandatoryInteger(KEY_CORRECTION_TASK_ID) : null;
        try {
            switch (taskAction) {
                case PROCESS -> taskActionService.assignTask(currentTask, message);
                case ERROR_OPEN -> taskActionService.reportProblem(currentTask, message, correctionTaskId);
                case ERROR_CLOSE -> taskActionService.resolveProblem(currentTask, message, correctionTaskId);
                case CLOSE -> taskActionService.closeTask(currentTask, message);
                case COMMENT -> taskActionService.addComment(currentTask, message);
                default -> throw new IllegalStateException("Unexpected value: " + taskAction);
            }
        } catch (TaskActionException e) {
            throw new ProcessorException(e.getMessage());
        }
    }

}
