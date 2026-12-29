/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.admin.web.internal.cdn.cache.tag.contributor;

import com.liferay.asset.display.page.model.AssetDisplayPageEntry;
import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNCacheTagsContributor.class)
public class AssetDisplayPageEntryCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<AssetDisplayPageEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		AssetDisplayPageEntry assetDisplayPageEntry,
		AssetDisplayPageEntry originalAssetDisplayPageEntry) {

		AssetDisplayPageEntry currentAssetDisplayPageEntry =
			(assetDisplayPageEntry != null) ? assetDisplayPageEntry :
				originalAssetDisplayPageEntry;

		cdnCacheTagBuilder.add(
			currentAssetDisplayPageEntry.getClassName(),
			currentAssetDisplayPageEntry.getClassPK());
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		AssetDisplayPageEntry assetDisplayPageEntry,
		AssetDisplayPageEntry originalAssetDisplayPageEntry) {

		if ((assetDisplayPageEntry != null) &&
			(originalAssetDisplayPageEntry != null) &&
			(assetDisplayPageEntry.getLayoutPageTemplateEntryId() ==
				originalAssetDisplayPageEntry.getLayoutPageTemplateEntryId()) &&
			(assetDisplayPageEntry.getPlid() ==
				originalAssetDisplayPageEntry.getPlid()) &&
			(assetDisplayPageEntry.getType() ==
				originalAssetDisplayPageEntry.getType())) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(
			assetDisplayPageEntry, originalAssetDisplayPageEntry);
	}

	@Override
	public Class<AssetDisplayPageEntry> getModelClass() {
		return AssetDisplayPageEntry.class;
	}

}