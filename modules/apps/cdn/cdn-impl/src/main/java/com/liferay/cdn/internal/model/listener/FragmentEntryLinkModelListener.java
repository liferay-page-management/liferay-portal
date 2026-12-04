/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.service.LayoutLocalService;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.fragment.model.FragmentEntryLink",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class FragmentEntryLinkModelListener
	extends BaseCDNModelListener<FragmentEntryLink> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		FragmentEntryLink originalFragmentEntryLink,
		FragmentEntryLink fragmentEntryLink) {

		FragmentEntryLink currentFragmentEntryLink = fragmentEntryLink;

		if (currentFragmentEntryLink == null) {
			currentFragmentEntryLink = originalFragmentEntryLink;
		}

		Layout layout = _layoutLocalService.fetchLayout(
			currentFragmentEntryLink.getPlid());

		if ((layout == null) || layout.isDraftLayout()) {
			return;
		}

		cdnCacheTagBuilder.add(Layout.class.getName(), layout.getPlid());
	}

	@Reference
	private LayoutLocalService _layoutLocalService;

}