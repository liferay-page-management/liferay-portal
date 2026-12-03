/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ModelListener;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.portal.kernel.model.Layout",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class LayoutModelListener extends BaseCDNModelListener<Layout> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, Layout originalLayout,
		Layout layout) {

		if (layout == null) {
			_addCacheTags(cdnCacheTagBuilder, originalLayout);
		}
		else if (originalLayout != null) {
			_addCacheTags(cdnCacheTagBuilder, originalLayout);
			_addCacheTags(cdnCacheTagBuilder, layout);
		}

		if (_isNavigationChange(originalLayout, layout)) {
			cdnCacheTagBuilder.add(
				Group.class.getName(), _getGroupId(originalLayout, layout));
		}
	}

	@Override
	public boolean isHardPurge(Layout originalLayout, Layout layout) {
		if ((originalLayout != null) &&
			((layout == null) ||
			 (!originalLayout.isPrivateLayout() && layout.isPrivateLayout()))) {

			return true;
		}

		return false;
	}

	private void _addCacheTags(
		CDNCacheTagBuilder cdnCacheTagBuilder, Layout layout) {

		if (layout.isDraftLayout()) {
			return;
		}

		if (!layout.isSystem()) {
			if (!layout.isPrivateLayout()) {
				cdnCacheTagBuilder.add(
					Layout.class.getName(), layout.getPlid());
			}

			return;
		}

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(layout.getPlid());

		if ((layoutPageTemplateEntry != null) &&
			((layoutPageTemplateEntry.getType() ==
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE) ||
			 (layoutPageTemplateEntry.getType() ==
				 LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT))) {

			cdnCacheTagBuilder.add(Layout.class.getName(), layout.getPlid());
		}
	}

	private long _getGroupId(Layout originalLayout, Layout layout) {
		if (layout == null) {
			return originalLayout.getGroupId();
		}

		return layout.getGroupId();
	}

	private boolean _isNavigationChange(Layout originalLayout, Layout layout) {
		boolean originalNavigationLayout = _isNavigationLayout(originalLayout);
		boolean navigationLayout = _isNavigationLayout(layout);

		if (!originalNavigationLayout && !navigationLayout) {
			return false;
		}

		if ((originalNavigationLayout != navigationLayout) ||
			(originalLayout.getParentLayoutId() !=
				layout.getParentLayoutId()) ||
			(originalLayout.getPriority() != layout.getPriority()) ||
			!Objects.equals(
				originalLayout.getFriendlyURL(), layout.getFriendlyURL()) ||
			!Objects.equals(originalLayout.getName(), layout.getName())) {

			return true;
		}

		return false;
	}

	private boolean _isNavigationLayout(Layout layout) {
		if ((layout == null) || layout.isDraftLayout() || layout.isHidden() ||
			layout.isPrivateLayout() || layout.isSystem()) {

			return false;
		}

		return true;
	}

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

}