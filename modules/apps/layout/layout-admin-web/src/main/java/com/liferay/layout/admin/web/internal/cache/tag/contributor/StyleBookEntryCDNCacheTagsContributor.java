/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.portal.kernel.model.Group;
import com.liferay.style.book.model.StyleBookEntry;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNCacheTagsContributor.class)
public class StyleBookEntryCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<StyleBookEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, StyleBookEntry styleBookEntry,
		StyleBookEntry originalStyleBookEntry) {

		StyleBookEntry currentStyleBookEntry =
			(styleBookEntry != null) ? styleBookEntry : originalStyleBookEntry;

		cdnCacheTagBuilder.add(
			Group.class.getName(), currentStyleBookEntry.getGroupId());
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		StyleBookEntry styleBookEntry, StyleBookEntry originalStyleBookEntry) {

		if ((originalStyleBookEntry == null) ||
			!originalStyleBookEntry.isHead()) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(styleBookEntry, originalStyleBookEntry);
	}

	@Override
	public Class<StyleBookEntry> getModelClass() {
		return StyleBookEntry.class;
	}

}