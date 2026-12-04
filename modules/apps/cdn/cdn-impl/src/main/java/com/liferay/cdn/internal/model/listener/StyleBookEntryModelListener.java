/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.style.book.model.StyleBookEntry;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.style.book.model.StyleBookEntry",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class StyleBookEntryModelListener
	extends BaseCDNModelListener<StyleBookEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		StyleBookEntry originalStyleBookEntry, StyleBookEntry styleBookEntry) {

		if ((originalStyleBookEntry == null) ||
			!originalStyleBookEntry.isHead()) {

			return;
		}

		cdnCacheTagBuilder.add(
			Group.class.getName(), originalStyleBookEntry.getGroupId());
	}

}