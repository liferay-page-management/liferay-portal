/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.portal.kernel.model.Group;
import com.liferay.site.navigation.model.SiteNavigationMenuItem;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNCacheTagsContributor.class)
public class SiteNavigationMenuItemCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<SiteNavigationMenuItem> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		SiteNavigationMenuItem siteNavigationMenuItem,
		SiteNavigationMenuItem originalSiteNavigationMenuItem) {

		SiteNavigationMenuItem currentSiteNavigationMenuItem =
			(siteNavigationMenuItem != null) ? siteNavigationMenuItem :
				originalSiteNavigationMenuItem;

		cdnCacheTagBuilder.add(
			Group.class.getName(), currentSiteNavigationMenuItem.getGroupId());
	}

	@Override
	public Class<SiteNavigationMenuItem> getModelClass() {
		return SiteNavigationMenuItem.class;
	}

}