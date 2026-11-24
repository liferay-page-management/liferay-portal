/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.internal.renderer;

import com.liferay.layout.renderer.LayoutPreviewRenderer;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Theme;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.servlet.ServletContextPool;
import com.liferay.portal.kernel.theme.ThemeUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.struts.Definition;
import com.liferay.portal.struts.TilesUtil;

import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = LayoutPreviewRenderer.class)
public class LayoutPreviewRendererImpl
	extends BaseLayoutRendererImpl implements LayoutPreviewRenderer {

	@Override
	public String render(
			Layout layout, Locale locale, long segmentsExperienceId)
		throws Exception {

		try (AutoCloseable autoCloseable =
				_layoutServiceContextHelper.getServiceContextAutoCloseable(
					layout)) {

			return render(
				layout, locale, segmentsExperienceId,
				ServiceContextThreadLocal.getServiceContext());
		}
	}

	@Override
	public String render(
			Layout layout, Locale locale, long segmentsExperienceId,
			ServiceContext serviceContext)
		throws Exception {

		return render(
			layout, locale, segmentsExperienceId, serviceContext,
			(httpServletRequest, themeDisplay) -> {
				httpServletRequest.setAttribute(
					TilesUtil.DEFINITION, _definition);

				Theme theme = themeDisplay.getTheme();

				String html = ThemeUtil.include(
					ServletContextPool.get(portal.getServletContextName()),
					httpServletRequest, themeDisplay.getResponse(),
					"portal_normal.ftl", theme, false);

				StringBundler sb =
					(StringBundler)httpServletRequest.getAttribute(
						WebKeys.LAYOUT_CONTENT);

				if (sb == null) {
					return html;
				}

				if (_log.isWarnEnabled()) {
					_log.warn(
						"Replacing all body content because theme " +
							theme.getThemeId() + " lacks a content include");
				}

				return ThemeUtil.replaceBodyContent(html, sb.toString());
			});
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutPreviewRendererImpl.class);

	private static final Definition _definition = new Definition(
		StringPool.BLANK,
		HashMapBuilder.put(
			"content", "/portal/layout_content.jsp"
		).put(
			"selectable", "true"
		).build());

	@Reference
	private LayoutServiceContextHelper _layoutServiceContextHelper;

}