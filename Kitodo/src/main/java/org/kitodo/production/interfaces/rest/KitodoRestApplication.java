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

import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.ServerProperties;

/**
 * JAX-RS application configuration of the Kitodo.Production REST interface. It is registered in web.xml as the
 * application of the Jersey servlet mapped to {@code /api/*}. All resources, providers and exception mappers in the
 * package {@code org.kitodo.production.interfaces.rest} and its subpackages are registered automatically.
 */
public class KitodoRestApplication extends ResourceConfig {

    /**
     * Create the REST application configuration: scan the REST package for resources and providers,
     * let Jersey set error status codes directly instead of using the servlet container's error pages and
     * use Jackson for JSON serialization.
     */
    public KitodoRestApplication() {
        packages("org.kitodo.production.interfaces.rest");
        property(ServerProperties.RESPONSE_SET_STATUS_OVER_SEND_ERROR, true);
        register(JacksonFeature.class);
    }

}
