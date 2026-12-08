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
import com.liferay.portal.kernel.model.LayoutSet;

import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNCacheTagsContributor.class)
public class LayoutSetCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<LayoutSet> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, LayoutSet layoutSet,
		LayoutSet originalLayoutSet) {

		cdnCacheTagBuilder.add(
			Group.class.getName(), originalLayoutSet.getGroupId());
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		LayoutSet layoutSet, LayoutSet originalLayoutSet) {

		if ((originalLayoutSet == null) ||
			originalLayoutSet.isPrivateLayout() ||
			_isUnchanged(layoutSet, originalLayoutSet)) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(layoutSet, originalLayoutSet);
	}

	@Override
	public long getGroupId(LayoutSet layoutSet) {
		return layoutSet.getGroupId();
	}

	@Override
	public Class<LayoutSet> getModelClass() {
		return LayoutSet.class;
	}

	private boolean _isUnchanged(
		LayoutSet layoutSet, LayoutSet originalLayoutSet) {

		if (layoutSet == null) {
			return false;
		}

		Map<String, Object> modelAttributes = layoutSet.getModelAttributes();
		Map<String, Object> originalModelAttributes =
			originalLayoutSet.getModelAttributes();

		for (Map.Entry<String, Object> entry : modelAttributes.entrySet()) {
			String key = entry.getKey();

			if (key.equals("modifiedDate") || key.equals("mvccVersion")) {
				continue;
			}

			if (!Objects.equals(
					entry.getValue(), originalModelAttributes.get(key))) {

				return false;
			}
		}

		return true;
	}

}
