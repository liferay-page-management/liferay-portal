/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.frontend.token.definition.FrontendTokenDefinition;
import com.liferay.frontend.token.definition.FrontendTokenDefinitionRegistry;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.LayoutTable;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.style.book.model.StyleBookEntry;

import java.util.List;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNCacheTagsContributor.class)
public class StyleBookEntryCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<StyleBookEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, StyleBookEntry styleBookEntry,
		StyleBookEntry originalStyleBookEntry) {

		StyleBookEntry currentStyleBookEntry =
			(styleBookEntry != null) ? styleBookEntry : originalStyleBookEntry;

		if (currentStyleBookEntry.isDefaultStyleBookEntry() &&
			_isActiveTheme(currentStyleBookEntry)) {

			cdnCacheTagBuilder.add(
				Group.class.getName(), currentStyleBookEntry.getGroupId());
		}

		List<Long> plids = _layoutLocalService.dslQuery(
			DSLQueryFactoryUtil.select(
				LayoutTable.INSTANCE.plid
			).from(
				LayoutTable.INSTANCE
			).where(
				LayoutTable.INSTANCE.companyId.eq(
					currentStyleBookEntry.getCompanyId()
				).and(
					LayoutTable.INSTANCE.styleBookEntryERC.eq(
						currentStyleBookEntry.getExternalReferenceCode())
				)
			));

		for (Long plid : plids) {
			cdnCacheTagBuilder.add(Layout.class.getName(), plid);
		}
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		StyleBookEntry styleBookEntry, StyleBookEntry originalStyleBookEntry) {

		if ((originalStyleBookEntry == null) ||
			!originalStyleBookEntry.isHead()) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(styleBookEntry, originalStyleBookEntry);
	}

	@Override
	public Class<StyleBookEntry> getModelClass() {
		return StyleBookEntry.class;
	}

	private boolean _isActiveTheme(StyleBookEntry styleBookEntry) {
		if (Validator.isNull(styleBookEntry.getThemeId())) {
			return true;
		}

		LayoutSet layoutSet = _layoutSetLocalService.fetchLayoutSet(
			styleBookEntry.getGroupId(), false);

		if (layoutSet == null) {
			return false;
		}

		FrontendTokenDefinition frontendTokenDefinition =
			_frontendTokenDefinitionRegistry.getFrontendTokenDefinition(
				layoutSet);

		if ((frontendTokenDefinition == null) ||
			!Objects.equals(
				frontendTokenDefinition.getThemeId(),
				styleBookEntry.getThemeId())) {

			return false;
		}

		return true;
	}

	@Reference
	private FrontendTokenDefinitionRegistry _frontendTokenDefinitionRegistry;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutSetLocalService _layoutSetLocalService;

}