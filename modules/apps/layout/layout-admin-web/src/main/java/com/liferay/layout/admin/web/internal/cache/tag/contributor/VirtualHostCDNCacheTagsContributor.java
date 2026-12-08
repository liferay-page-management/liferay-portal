/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.VirtualHost;
import com.liferay.portal.kernel.service.LayoutSetLocalService;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNCacheTagsContributor.class)
public class VirtualHostCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<VirtualHost> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, VirtualHost virtualHost,
		VirtualHost originalVirtualHost) {

		if (originalVirtualHost != null) {
			_addCacheTag(cdnCacheTagBuilder, originalVirtualHost);
		}

		if (virtualHost != null) {
			_addCacheTag(cdnCacheTagBuilder, virtualHost);
		}
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		VirtualHost virtualHost, VirtualHost originalVirtualHost) {

		if ((virtualHost != null) && (originalVirtualHost != null) &&
			Objects.equals(
				virtualHost.getHostname(), originalVirtualHost.getHostname()) &&
			Objects.equals(
				virtualHost.getLanguageId(),
				originalVirtualHost.getLanguageId()) &&
			(virtualHost.getLayoutSetId() ==
				originalVirtualHost.getLayoutSetId())) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(virtualHost, originalVirtualHost);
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

	@Override
	public Class<VirtualHost> getModelClass() {
		return VirtualHost.class;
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
