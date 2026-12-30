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
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.jspecify.annotations.NonNull;
import org.kitodo.data.database.beans.Client;
import org.kitodo.production.interfaces.rest.RestErrorResponseWriter;
import org.kitodo.production.services.ServiceManager;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * This filter checks requests from already authorized users by the previous AuthorizationFilter against the REST interface.
 * It determines the client with which the user tries to access the REST API and checks whether the user has the permission
 * to use the REST interface in that client.
 * If the user
 * - has only one client assigned and does not specify a different client using the "X-Kitodo-Client" header in the
 * request, this client will be used for the check.
 * - has more than one client assigned and does not specify which client to use using the "X-Kitodo-Client" header,
 * a "Bad Request" will be returned
 * - specifies a non-numeric value as client ID via the "X-Kitodo-Client" header a "Bad request" will be returned
 * - specifies a client that is not assigned to him, a "Forbidden" will be returned
 * - specifies a client via which he does not have the permission to use the REST interface, a "Forbidden" will be returned
 * In all error cases a message explaining the problem will be returned as well.
 */
public class RestClientFilter extends OncePerRequestFilter {

    private static final String KITODO_CLIENT_HEADER = "X-Kitodo-Client";
    private static final String BAD_REQUEST = "Bad Request";
    private static final String FORBIDDEN = "Forbidden";

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        SecurityUserDetails authenticatedUser = ServiceManager.getUserService().getAuthenticatedUser();
        List<Client> userClients = ServiceManager.getUserService().getAvailableClientsOfCurrentUser();
        Client restClient;
        String clientIdString = request.getHeader(KITODO_CLIENT_HEADER);
        if (Objects.nonNull(clientIdString)) {
            int clientId;
            try {
                clientId = Integer.parseInt(clientIdString);
            } catch (NumberFormatException e) {
                RestErrorResponseWriter.write(response, HttpServletResponse.SC_BAD_REQUEST, BAD_REQUEST,
                        "Given client ID is not numeric");
                return;
            }
            Optional<Client> clientMatch = userClients.stream().filter(client -> client.getId() == clientId).findFirst();
            if (clientMatch.isEmpty()) {
                RestErrorResponseWriter.write(response, HttpServletResponse.SC_FORBIDDEN, FORBIDDEN,
                        "Client not assigned to user");
                return;
            }
            restClient = clientMatch.get();
        } else {
            if (userClients.size() == 1) {
                restClient = userClients.getFirst();
            } else {
                RestErrorResponseWriter.write(response, HttpServletResponse.SC_BAD_REQUEST, BAD_REQUEST,
                        String.format("User with multiple assigned clients needs to specify '%s' header when requesting REST interface",
                        KITODO_CLIENT_HEADER));
                return;
            }
        }
        authenticatedUser.setSessionClient(restClient);
        if (ServiceManager.getSecurityAccessService().hasAuthorityToUseRestInterface()) {
            filterChain.doFilter(request, response);
        } else {
            RestErrorResponseWriter.write(response, HttpServletResponse.SC_FORBIDDEN, FORBIDDEN,
                    "User does not have the permission to use the REST interface using the determined client");
        }
    }
}
