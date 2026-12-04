/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.model.VirtualHost;
import com.liferay.portal.kernel.service.LayoutSetLocalService;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.portal.kernel.model.VirtualHost",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class VirtualHostModelListener
	extends BaseCDNModelListener<VirtualHost> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, VirtualHost originalVirtualHost,
		VirtualHost virtualHost) {

		if ((originalVirtualHost != null) && (virtualHost != null) &&
			Objects.equals(
				originalVirtualHost.getHostname(), virtualHost.getHostname()) &&
			Objects.equals(
				originalVirtualHost.getLanguageId(),
				virtualHost.getLanguageId()) &&
			(originalVirtualHost.getLayoutSetId() ==
				virtualHost.getLayoutSetId())) {

			return;
		}

		if (originalVirtualHost != null) {
			_addCacheTag(cdnCacheTagBuilder, originalVirtualHost);
		}

		if (virtualHost != null) {
			_addCacheTag(cdnCacheTagBuilder, virtualHost);
		}
	}

	@Override
	public long getCompanyId(VirtualHost virtualHost) {
		return virtualHost.getCompanyId();
	}

	@Override
	public long getGroupId(VirtualHost virtualHost) {
		LayoutSet layoutSet = _layoutSetLocalService.fetchLayoutSet(
			virtualHost.getLayoutSetId());

		if (layoutSet == null) {
			return 0;
		}

		return layoutSet.getGroupId();
	}

	private void _addCacheTag(
		CDNCacheTagBuilder cdnCacheTagBuilder, VirtualHost virtualHost) {

		if (virtualHost.getLayoutSetId() == 0) {
			cdnCacheTagBuilder.add(
				Company.class.getName(), virtualHost.getCompanyId());

			return;
		}

		LayoutSet layoutSet = _layoutSetLocalService.fetchLayoutSet(
			virtualHost.getLayoutSetId());

		if ((layoutSet == null) || layoutSet.isPrivateLayout()) {
			return;
		}

		cdnCacheTagBuilder.add(Group.class.getName(), layoutSet.getGroupId());
	}

	@Reference
	private LayoutSetLocalService _layoutSetLocalService;

}