/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class LayoutPageTemplateEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testContribute() {
		LayoutPageTemplateEntry defaultLayoutPageTemplateEntry =
			_mockLayoutPageTemplateEntry(
				true, LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE);
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_mockLayoutPageTemplateEntry(
				false, LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE);

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(null, defaultLayoutPageTemplateEntry));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				defaultLayoutPageTemplateEntry,
				defaultLayoutPageTemplateEntry));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				layoutPageTemplateEntry, defaultLayoutPageTemplateEntry));

		Set<String> cacheTags = Collections.singleton(
			_CACHE_TAG_NAMESPACE + "p" + _PLID);

		Assert.assertEquals(
			cacheTags,
			_contribute(
				defaultLayoutPageTemplateEntry, layoutPageTemplateEntry));
		Assert.assertEquals(
			cacheTags, _contribute(layoutPageTemplateEntry, null));

		LayoutPageTemplateEntry basicLayoutPageTemplateEntry =
			_mockLayoutPageTemplateEntry(
				true, LayoutPageTemplateEntryTypeConstants.BASIC);

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				basicLayoutPageTemplateEntry,
				_mockLayoutPageTemplateEntry(
					false, LayoutPageTemplateEntryTypeConstants.BASIC)));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(basicLayoutPageTemplateEntry, null));
	}

	private Set<String> _contribute(
		LayoutPageTemplateEntry originalLayoutPageTemplateEntry,
		LayoutPageTemplateEntry layoutPageTemplateEntry) {

		CDNCacheTagBuilder cdnCacheTagBuilder = new CDNCacheTagBuilder(
			_CACHE_TAG_NAMESPACE);

		_layoutPageTemplateEntryModelListener.contribute(
			cdnCacheTagBuilder, originalLayoutPageTemplateEntry,
			layoutPageTemplateEntry);

		return cdnCacheTagBuilder.build();
	}

	private LayoutPageTemplateEntry _mockLayoutPageTemplateEntry(
		boolean defaultTemplate, int type) {

		LayoutPageTemplateEntry layoutPageTemplateEntry = Mockito.mock(
			LayoutPageTemplateEntry.class);

		Mockito.when(
			layoutPageTemplateEntry.getPlid()
		).thenReturn(
			_PLID
		);

		Mockito.when(
			layoutPageTemplateEntry.getType()
		).thenReturn(
			type
		);

		Mockito.when(
			layoutPageTemplateEntry.isDefaultTemplate()
		).thenReturn(
			defaultTemplate
		);

		return layoutPageTemplateEntry;
	}

	private static final String _CACHE_TAG_NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _PLID = RandomTestUtil.randomLong();

	private final LayoutPageTemplateEntryModelListener
		_layoutPageTemplateEntryModelListener =
			new LayoutPageTemplateEntryModelListener();

}