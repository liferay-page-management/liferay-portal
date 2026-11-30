/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.layout.page.template.model.LayoutPageTemplateEntry",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class LayoutPageTemplateEntryModelListener
	extends BaseCDNModelListener<LayoutPageTemplateEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		LayoutPageTemplateEntry originalLayoutPageTemplateEntry,
		LayoutPageTemplateEntry layoutPageTemplateEntry) {

		if ((originalLayoutPageTemplateEntry == null) ||
			(originalLayoutPageTemplateEntry.getType() !=
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE)) {

			return;
		}

		if ((layoutPageTemplateEntry == null) ||
			(originalLayoutPageTemplateEntry.isDefaultTemplate() &&
			 !layoutPageTemplateEntry.isDefaultTemplate())) {

			cdnCacheTagBuilder.add(
				Layout.class.getName(),
				originalLayoutPageTemplateEntry.getPlid());
		}
	}

}