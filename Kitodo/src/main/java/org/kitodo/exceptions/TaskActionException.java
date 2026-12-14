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

package org.kitodo.exceptions;

/**
 * Exception that is thrown when an error occurs while trying to perform an action in the TaskActionService.
 */
public class TaskActionException extends Exception {

    /**
     * Constructor with given message.
     *
     * @param message as String
     */
    public TaskActionException(String message) {
        super(message);
    }
}
