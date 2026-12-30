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

package org.kitodo.production.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.NonNull;
import org.kitodo.production.interfaces.rest.RestErrorResponseWriter;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * Answers unauthenticated requests against the REST interface (missing or invalid credentials) with status 401 and a
 * JSON error object. The response is written directly instead of using {@code sendError}, so the servlet container
 * does not forward the request to an error page of the web interface.
 */
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger logger = LogManager.getLogger(RestAuthenticationEntryPoint.class);

    @Override
    public void commence(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                         AuthenticationException authException)
            throws IOException {
        logger.warn("REST authentication failed: {}", authException.getMessage());
        response.setHeader("WWW-Authenticate", "Basic realm=\"Kitodo\"");
        RestErrorResponseWriter.write(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", "Missing or invalid credentials.");
    }
}
