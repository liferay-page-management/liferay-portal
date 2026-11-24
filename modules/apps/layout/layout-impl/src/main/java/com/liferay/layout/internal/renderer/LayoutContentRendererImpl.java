/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.internal.renderer;

import com.liferay.layout.renderer.LayoutContentRenderer;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.WebKeys;

import java.util.Locale;

import org.osgi.service.component.annotations.Component;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@Component(service = LayoutContentRenderer.class)
public class LayoutContentRendererImpl
	extends BaseLayoutRendererImpl implements LayoutContentRenderer {

	@Override
	public String render(
			Layout layout, Locale locale, long segmentsExperienceId,
			ServiceContext serviceContext)
		throws Exception {

		return render(
			layout, locale, segmentsExperienceId, serviceContext,
			(httpServletRequest, themeDisplay) -> {
				StringBundler sb =
					(StringBundler)httpServletRequest.getAttribute(
						WebKeys.LAYOUT_CONTENT);

				if (sb == null) {
					return StringPool.BLANK;
				}

				return sb.toString();
			});
	}

}