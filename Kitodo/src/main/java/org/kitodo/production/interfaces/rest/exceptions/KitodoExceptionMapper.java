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

package org.kitodo.production.interfaces.rest.exceptions;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kitodo.exceptions.KitodoScriptNotAllowedException;
import org.kitodo.exceptions.TaskActionException;
import org.kitodo.production.interfaces.rest.dto.ErrorDTO;

/**
 * Custom ExceptionMapper that maps all exceptions not already handled by the {@code WebApplicationExceptionMapper}
 * to corresponding HTTP responses with status code and JSON content.
 */
@Provider
public class KitodoExceptionMapper implements ExceptionMapper<Exception> {

    private static final Logger logger = LogManager.getLogger(KitodoExceptionMapper.class);

    @Override
    public Response toResponse(Exception exception) {
        if (exception instanceof TaskActionException) {
            logger.warn(exception.getMessage());
            return createErrorResponse(Response.Status.CONFLICT, exception.getMessage());
        }
        if (exception instanceof KitodoScriptNotAllowedException) {
            logger.warn(exception.getMessage());
            return createErrorResponse(Response.Status.FORBIDDEN, exception.getMessage());
        }
        logger.error("Unexpected error in REST request", exception);
        return createErrorResponse(Response.Status.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    private Response createErrorResponse(Response.Status status, String message) {
        return Response.status(status)
                .entity(new ErrorDTO(status.getStatusCode(), status.getReasonPhrase(), message))
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
