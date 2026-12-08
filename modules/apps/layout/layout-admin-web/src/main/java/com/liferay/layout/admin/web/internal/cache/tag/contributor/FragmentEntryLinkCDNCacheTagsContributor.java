/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.LayoutLocalService;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNCacheTagsContributor.class)
public class FragmentEntryLinkCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<FragmentEntryLink> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		FragmentEntryLink fragmentEntryLink,
		FragmentEntryLink originalFragmentEntryLink) {

		FragmentEntryLink currentFragmentEntryLink =
			(fragmentEntryLink != null) ? fragmentEntryLink :
				originalFragmentEntryLink;

		cdnCacheTagBuilder.add(
			Layout.class.getName(), currentFragmentEntryLink.getPlid());
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		FragmentEntryLink fragmentEntryLink,
		FragmentEntryLink originalFragmentEntryLink) {

		FragmentEntryLink currentFragmentEntryLink =
			(fragmentEntryLink != null) ? fragmentEntryLink :
				originalFragmentEntryLink;

		Layout layout = _layoutLocalService.fetchLayout(
			currentFragmentEntryLink.getPlid());

		if ((layout == null) || layout.isDraftLayout()) {
			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(
			fragmentEntryLink, originalFragmentEntryLink);
	}

	@Override
	public Class<FragmentEntryLink> getModelClass() {
		return FragmentEntryLink.class;
	}

	@Reference
	private LayoutLocalService _layoutLocalService;

}
