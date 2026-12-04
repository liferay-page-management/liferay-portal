/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.ModelListener;

import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.portal.kernel.model.LayoutSet",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class LayoutSetModelListener extends BaseCDNModelListener<LayoutSet> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, LayoutSet originalLayoutSet,
		LayoutSet layoutSet) {

		if ((originalLayoutSet == null) ||
			originalLayoutSet.isPrivateLayout() ||
			_isUnchanged(originalLayoutSet, layoutSet)) {

			return;
		}

		cdnCacheTagBuilder.add(
			Group.class.getName(), originalLayoutSet.getGroupId());
	}

	@Override
	public long getGroupId(LayoutSet layoutSet) {
		return layoutSet.getGroupId();
	}

	private boolean _isUnchanged(
		LayoutSet originalLayoutSet, LayoutSet layoutSet) {

		if (layoutSet == null) {
			return false;
		}

		Map<String, Object> originalModelAttributes =
			originalLayoutSet.getModelAttributes();
		Map<String, Object> modelAttributes = layoutSet.getModelAttributes();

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