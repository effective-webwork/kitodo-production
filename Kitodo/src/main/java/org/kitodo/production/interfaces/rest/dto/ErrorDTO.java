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

package org.kitodo.production.interfaces.rest.dto;

/**
 * Data transfer object for error messages.
 *
 * @param status HTTP status code
 * @param error error type
 * @param message error description
 */
public record ErrorDTO(int status, String error, String message) {
}
