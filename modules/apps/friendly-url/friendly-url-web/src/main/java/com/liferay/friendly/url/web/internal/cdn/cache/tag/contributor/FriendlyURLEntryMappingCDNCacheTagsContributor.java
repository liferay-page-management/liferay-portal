/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.friendly.url.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.friendly.url.model.FriendlyURLEntryMapping;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNCacheTagsContributor.class)
public class FriendlyURLEntryMappingCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<FriendlyURLEntryMapping> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		FriendlyURLEntryMapping friendlyURLEntryMapping,
		FriendlyURLEntryMapping originalFriendlyURLEntryMapping) {

		cdnCacheTagBuilder.add(
			friendlyURLEntryMapping.getClassName(),
			friendlyURLEntryMapping.getClassPK());
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		FriendlyURLEntryMapping friendlyURLEntryMapping,
		FriendlyURLEntryMapping originalFriendlyURLEntryMapping) {

		if ((friendlyURLEntryMapping == null) ||
			(originalFriendlyURLEntryMapping == null) ||
			(friendlyURLEntryMapping.getFriendlyURLEntryId() ==
				originalFriendlyURLEntryMapping.getFriendlyURLEntryId())) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(
			friendlyURLEntryMapping, originalFriendlyURLEntryMapping);
	}

	@Override
	public Class<FriendlyURLEntryMapping> getModelClass() {
		return FriendlyURLEntryMapping.class;
	}

}