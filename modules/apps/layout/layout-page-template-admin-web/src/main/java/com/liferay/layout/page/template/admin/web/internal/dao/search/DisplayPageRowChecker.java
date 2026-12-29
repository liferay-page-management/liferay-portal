/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.admin.web.internal.dao.search;

import com.liferay.layout.page.template.model.LayoutPageTemplateCollection;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.search.EmptyOnClickRowChecker;
import com.liferay.portal.kernel.dao.search.ResultRow;
import com.liferay.portal.kernel.util.StringUtil;

import jakarta.portlet.PortletResponse;

import jakarta.servlet.http.HttpServletRequest;

/**
 * @author Alvaro Fernandez
 */
public class DisplayPageRowChecker extends EmptyOnClickRowChecker {

	public DisplayPageRowChecker(PortletResponse portletResponse) {
		super(portletResponse);
	}

	@Override
	public String getRowCheckBox(
		HttpServletRequest httpServletRequest, ResultRow resultRow) {

		Object object = resultRow.getObject();

		String name = getRowIds();

		if (object instanceof LayoutPageTemplateCollection) {
			name += LayoutPageTemplateCollection.class.getSimpleName();
		}

		return getRowCheckBox(
			httpServletRequest, isChecked(object), isDisabled(object), name,
			resultRow.getPrimaryKey(), StringUtil.quote(name),
			StringUtil.quote(getAllRowIds()), StringPool.BLANK);
	}

}