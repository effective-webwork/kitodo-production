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

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import org.kitodo.production.interfaces.rest.dto.ErrorDTO;

/**
 * Custom ExceptionMapper that maps exceptions of type {@code WebApplicationException}
 * thrown by Jersey to corresponding HTTP responses with status code and JSON content.
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {
    @Override
    public Response toResponse(WebApplicationException exception) {
        Response.StatusType status = exception.getResponse().getStatusInfo();
        return Response.status(status)
                .entity(new ErrorDTO(status.getStatusCode(), status.getReasonPhrase(), exception.getMessage()))
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
