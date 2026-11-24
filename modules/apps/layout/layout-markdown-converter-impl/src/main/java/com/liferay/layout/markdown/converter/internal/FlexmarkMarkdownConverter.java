/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.converter.internal;

import com.liferay.layout.markdown.converter.MarkdownConverter;

import com.vladsch.flexmark.html2md.converter.FlexmarkHtmlConverter;
import com.vladsch.flexmark.util.data.MutableDataSet;

import org.osgi.service.component.annotations.Component;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@Component(service = MarkdownConverter.class)
public class FlexmarkMarkdownConverter implements MarkdownConverter {

	@Override
	public String convert(String html) {
		return _flexmarkHtmlConverter.convert(html);
	}

	private final FlexmarkHtmlConverter _flexmarkHtmlConverter =
		FlexmarkHtmlConverter.builder(
			new MutableDataSet(
			).set(
				FlexmarkHtmlConverter.SETEXT_HEADINGS, Boolean.FALSE
			)
		).build();

}