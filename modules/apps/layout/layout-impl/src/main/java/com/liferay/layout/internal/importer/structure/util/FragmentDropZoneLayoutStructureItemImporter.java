/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.internal.importer.structure.util;

import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.headless.delivery.dto.v1_0.PageElement;
import com.liferay.layout.internal.importer.LayoutStructureItemImporterContext;
import com.liferay.layout.util.structure.FragmentDropZoneLayoutStructureItem;
import com.liferay.layout.util.structure.FragmentStyledLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.Map;
import java.util.Set;

/**
 * @author Jürgen Kappler
 */
public class FragmentDropZoneLayoutStructureItemImporter
	extends BaseLayoutStructureItemImporter
	implements LayoutStructureItemImporter {

	public FragmentDropZoneLayoutStructureItemImporter(
		FragmentEntryLinkLocalService fragmentEntryLinkLocalService) {

		_fragmentEntryLinkLocalService = fragmentEntryLinkLocalService;
	}

	@Override
	public LayoutStructureItem addLayoutStructureItem(
			LayoutStructure layoutStructure,
			LayoutStructureItemImporterContext
				layoutStructureItemImporterContext,
			PageElement pageElement, Set<String> warningMessages)
		throws Exception {

		FragmentDropZoneLayoutStructureItem
			fragmentDropZoneLayoutStructureItem =
				(FragmentDropZoneLayoutStructureItem)
					layoutStructure.addFragmentDropZoneLayoutStructureItem(
						layoutStructureItemImporterContext.getItemId(
							pageElement),
						layoutStructureItemImporterContext.getParentItemId(),
						layoutStructureItemImporterContext.getPosition());

		if (pageElement.getDefinition() == null) {
			return fragmentDropZoneLayoutStructureItem;
		}

		Map<String, Object> definitionMap = getDefinitionMap(
			pageElement.getDefinition());

		if ((definitionMap == null) ||
			!definitionMap.containsKey("fragmentDropZoneId")) {

			return fragmentDropZoneLayoutStructureItem;
		}

		String fragmentDropZoneId = GetterUtil.getString(
			definitionMap.get("fragmentDropZoneId"), null);

		if ((fragmentDropZoneId != null) &&
			fragmentDropZoneId.contains(_NAMESPACE_PLACEHOLDER)) {

			String namespace = _getNamespace(
				layoutStructure,
				layoutStructureItemImporterContext.getParentItemId());

			if (namespace != null) {
				fragmentDropZoneId = StringUtil.replace(
					fragmentDropZoneId, _NAMESPACE_PLACEHOLDER, namespace);
			}
		}

		fragmentDropZoneLayoutStructureItem.setFragmentDropZoneId(
			fragmentDropZoneId);

		return fragmentDropZoneLayoutStructureItem;
	}

	@Override
	public PageElement.Type getPageElementType() {
		return PageElement.Type.FRAGMENT_DROP_ZONE;
	}

	private String _getNamespace(
		LayoutStructure layoutStructure, String parentItemId) {

		LayoutStructureItem parentLayoutStructureItem =
			layoutStructure.getLayoutStructureItem(parentItemId);

		if (!(parentLayoutStructureItem instanceof
				FragmentStyledLayoutStructureItem)) {

			return null;
		}

		FragmentStyledLayoutStructureItem fragmentStyledLayoutStructureItem =
			(FragmentStyledLayoutStructureItem)parentLayoutStructureItem;

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentStyledLayoutStructureItem.getFragmentEntryLinkId());

		if (fragmentEntryLink == null) {
			return null;
		}

		return fragmentEntryLink.getNamespace();
	}

	private static final String _NAMESPACE_PLACEHOLDER = "[$NAMESPACE$]";

	private final FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

}