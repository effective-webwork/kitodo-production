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

package org.kitodo.production.interfaces.rest;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.ws.rs.core.MediaType;

import org.kitodo.production.interfaces.rest.dto.ErrorDTO;

/**
 * Helper class that provides a method to write a custom error response for requests against the REST interface.
 */
public class RestErrorResponseWriter {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * Directly write response to request back to calling client.
     *
     * @param response HttpServletResponse response to request
     * @param status HTTP status code
     * @param error error type
     * @param message error description
     * @throws IOException when reading output stream from response fails
     */
    public static void write(HttpServletResponse response, int status, String error, String message) throws IOException {
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON);
        response.setStatus(status);
        OBJECT_MAPPER.writeValue(response.getOutputStream(), new ErrorDTO(status, error, message));
    }
}
