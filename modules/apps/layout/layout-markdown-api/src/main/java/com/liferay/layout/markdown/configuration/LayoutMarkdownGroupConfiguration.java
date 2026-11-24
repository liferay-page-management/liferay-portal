/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.configuration;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@ExtendedObjectClassDefinition(
	category = "pages", featureFlagKey = "LPD-100037",
	scope = ExtendedObjectClassDefinition.Scope.GROUP
)
@Meta.OCD(
	id = "com.liferay.layout.markdown.configuration.LayoutMarkdownGroupConfiguration",
	localization = "content/Language",
	name = "layout-markdown-group-configuration-name"
)
public interface LayoutMarkdownGroupConfiguration {

	/**
	 * Returns how long a rendered Markdown document is cached, in minutes.
	 * Zero disables caching.
	 */
	@Meta.AD(
		deflt = "5", description = "markdown-cache-expiration-time-description",
		max = "99999", min = "0", name = "markdown-cache-expiration-time-name",
		required = false
	)
	public int markdownCacheExpirationTime();

}