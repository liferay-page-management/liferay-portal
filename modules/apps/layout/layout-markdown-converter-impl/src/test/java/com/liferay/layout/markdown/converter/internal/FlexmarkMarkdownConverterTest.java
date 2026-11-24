/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.converter.internal;

import com.liferay.layout.markdown.converter.MarkdownConverter;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Balázs Sáfrány-Kovalik
 */
public class FlexmarkMarkdownConverterTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-114041")
	public void testConvertHeading() {
		Assert.assertEquals("# Title", _convert("<h1>Title</h1>"));
	}

	@Test
	@TestInfo("LPD-114041")
	public void testConvertLink() {
		Assert.assertEquals(
			"[Liferay](https://liferay.com)",
			_convert("<p><a href=\"https://liferay.com\">Liferay</a></p>"));
	}

	@Test
	@TestInfo("LPD-114041")
	public void testConvertNestedMarkup() {
		Assert.assertEquals(
			"## Section\n\nA **bold** word.",
			_convert(
				"<div><h2>Section</h2><p>A <strong>bold</strong> word.</p>" +
					"</div>"));
	}

	@Test
	@TestInfo("LPD-114041")
	public void testConvertParagraph() {
		Assert.assertEquals("Hello world.", _convert("<p>Hello world.</p>"));
	}

	@Test
	@TestInfo("LPD-114041")
	public void testConvertUnorderedList() {
		Assert.assertEquals(
			"* One\n* Two", _convert("<ul><li>One</li><li>Two</li></ul>"));
	}

	private String _convert(String html) {
		String markdown = _markdownConverter.convert(html);

		return markdown.trim();
	}

	private final MarkdownConverter _markdownConverter =
		new FlexmarkMarkdownConverter();

}