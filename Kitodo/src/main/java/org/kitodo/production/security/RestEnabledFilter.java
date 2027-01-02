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

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.ws.rs.core.Response;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.NonNull;
import org.kitodo.config.ConfigCore;
import org.kitodo.config.enums.ParameterCore;
import org.kitodo.production.interfaces.rest.RestErrorResponseWriter;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filter that checks whether REST is enabled.
 * If REST is enabled, the filter passes requests to the REST interface to the next filter in the filter chain.
 * If REST is disabled, the filter directly responds with 404 to requests to the REST interface without passing them on.
 */
public class RestEnabledFilter extends OncePerRequestFilter {

    private static final Logger logger = LogManager.getLogger(RestEnabledFilter.class);

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        if (ConfigCore.getBooleanParameterOrDefaultValue(ParameterCore.REST_ENABLED)) {
            filterChain.doFilter(request, response);
        } else {
            logger.info("Request to disabled REST interface rejected.");
            RestErrorResponseWriter.write(response, HttpServletResponse.SC_NOT_FOUND, Response.Status.NOT_FOUND.getReasonPhrase(),
                    "The REST interface is not enabled on this Kitodo instance.");
        }
    }
}
