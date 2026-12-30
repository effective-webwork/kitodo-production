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

package org.kitodo.production.interfaces.rest.resources;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import org.kitodo.production.KitodoProduction;
import org.kitodo.production.interfaces.rest.dto.InfoDTO;

/**
 * Class containing a REST endpoint to retrieve basic information about the application.
 */
@Path("/v1")
public class InfoResource {

    /**
     * Endpoint for retrieving general info about Kitodo. Currently, returns only the application version as JSON.
     *
     * @return Kitodo application version as JSON response
     */
    @GET
    @Path("/info")
    @Produces(MediaType.APPLICATION_JSON)
    public InfoDTO info() {
        String version = KitodoProduction.getInstance().getVersionInformation().getVersion();
        return new InfoDTO(version);
    }

}
