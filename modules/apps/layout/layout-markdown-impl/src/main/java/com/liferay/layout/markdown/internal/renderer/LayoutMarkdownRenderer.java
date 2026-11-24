/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.internal.renderer;

import com.liferay.info.item.ClassPKInfoItemIdentifier;
import com.liferay.info.item.InfoItemIdentifier;
import com.liferay.info.item.InfoItemReference;
import com.liferay.layout.markdown.converter.MarkdownConverter;
import com.liferay.layout.markdown.renderer.MarkdownRenderer;
import com.liferay.layout.renderer.LayoutContentRenderer;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@Component(service = MarkdownRenderer.class)
public class LayoutMarkdownRenderer implements MarkdownRenderer {

	@Override
	public String render(InfoItemReference infoItemReference, Locale locale)
		throws Exception {

		long classPK = _getClassPK(infoItemReference);

		Layout layout = _layoutLocalService.getLayout(classPK);

		try (AutoCloseable autoCloseable =
				_layoutServiceContextHelper.getServiceContextAutoCloseable(
					layout)) {

			return _markdownConverter.convert(
				_layoutContentRenderer.render(
					layout, locale,
					_segmentsExperienceLocalService.
						fetchDefaultSegmentsExperienceId(classPK),
					ServiceContextThreadLocal.getServiceContext()));
		}
	}

	private long _getClassPK(InfoItemReference infoItemReference) {
		InfoItemIdentifier infoItemIdentifier =
			infoItemReference.getInfoItemIdentifier();

		if (!(infoItemIdentifier instanceof ClassPKInfoItemIdentifier)) {
			throw new IllegalArgumentException(
				"Unsupported info item identifier " + infoItemIdentifier);
		}

		ClassPKInfoItemIdentifier classPKInfoItemIdentifier =
			(ClassPKInfoItemIdentifier)infoItemIdentifier;

		return classPKInfoItemIdentifier.getClassPK();
	}

	@Reference
	private LayoutContentRenderer _layoutContentRenderer;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutServiceContextHelper _layoutServiceContextHelper;

	@Reference
	private MarkdownConverter _markdownConverter;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}