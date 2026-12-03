/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class LayoutModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_layoutModelListener, "_layoutPageTemplateEntryLocalService",
			_layoutPageTemplateEntryLocalService);
	}

	@Test
	@TestInfo("LPD-115753")
	public void testContribute() {
		String groupCacheTag = _NAMESPACE + "group" + _GROUP_ID;
		String layoutCacheTag = _NAMESPACE + "layout" + _PLID;

		Layout layout = _mockLayout();

		Assert.assertEquals(
			Collections.singleton(groupCacheTag), _contribute(null, layout));
		Assert.assertEquals(
			Collections.singleton(layoutCacheTag),
			_contribute(layout, _mockLayout()));
		Assert.assertEquals(
			SetUtil.fromArray(layoutCacheTag, groupCacheTag),
			_contribute(layout, null));

		for (Layout navigationChangeLayout :
				new Layout[] {
					_mockLayout(
						RandomTestUtil.randomString(), _NAME, _PARENT_LAYOUT_ID,
						_PRIORITY),
					_mockLayout(
						_FRIENDLY_URL, RandomTestUtil.randomString(),
						_PARENT_LAYOUT_ID, _PRIORITY),
					_mockLayout(
						_FRIENDLY_URL, _NAME, RandomTestUtil.randomLong(),
						_PRIORITY),
					_mockLayout(
						_FRIENDLY_URL, _NAME, _PARENT_LAYOUT_ID,
						RandomTestUtil.randomInt())
				}) {

			Assert.assertEquals(
				SetUtil.fromArray(layoutCacheTag, groupCacheTag),
				_contribute(layout, navigationChangeLayout));
		}

		Layout hiddenLayout = _mockLayout();

		Mockito.when(
			hiddenLayout.isHidden()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, hiddenLayout));
		Assert.assertEquals(
			SetUtil.fromArray(layoutCacheTag, groupCacheTag),
			_contribute(layout, hiddenLayout));
		Assert.assertEquals(
			SetUtil.fromArray(layoutCacheTag, groupCacheTag),
			_contribute(hiddenLayout, layout));
		Assert.assertEquals(
			Collections.singleton(layoutCacheTag),
			_contribute(hiddenLayout, null));

		Layout draftLayout = _mockLayout();

		Mockito.when(
			draftLayout.isDraftLayout()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(draftLayout, draftLayout));

		Layout privateLayout = _mockLayout();

		Mockito.when(
			privateLayout.isPrivateLayout()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(privateLayout, null));
		Assert.assertEquals(
			SetUtil.fromArray(layoutCacheTag, groupCacheTag),
			_contribute(layout, privateLayout));
	}

	@Test
	@TestInfo("LPD-115753")
	public void testContributeWithSystemLayout() {
		Layout layout = _mockLayout();

		Mockito.when(
			layout.isSystem()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(layout, layout));

		LayoutPageTemplateEntry layoutPageTemplateEntry = Mockito.mock(
			LayoutPageTemplateEntry.class);

		Mockito.when(
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(_PLID)
		).thenReturn(
			layoutPageTemplateEntry
		);

		Mockito.when(
			layoutPageTemplateEntry.getType()
		).thenReturn(
			LayoutPageTemplateEntryTypeConstants.BASIC
		);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(layout, layout));

		Mockito.when(
			layoutPageTemplateEntry.getType()
		).thenReturn(
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE
		);

		Assert.assertEquals(
			Collections.singleton(_NAMESPACE + "layout" + _PLID),
			_contribute(layout, layout));

		Mockito.when(
			layoutPageTemplateEntry.getType()
		).thenReturn(
			LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT
		);

		Assert.assertEquals(
			Collections.singleton(_NAMESPACE + "layout" + _PLID),
			_contribute(layout, layout));
	}

	@Test
	@TestInfo("LPD-115753")
	public void testIsHardPurge() {
		Layout layout = _mockLayout();

		Assert.assertFalse(_layoutModelListener.isHardPurge(null, layout));
		Assert.assertFalse(
			_layoutModelListener.isHardPurge(layout, _mockLayout()));
		Assert.assertTrue(_layoutModelListener.isHardPurge(layout, null));

		Layout privateLayout = _mockLayout();

		Mockito.when(
			privateLayout.isPrivateLayout()
		).thenReturn(
			true
		);

		Assert.assertTrue(
			_layoutModelListener.isHardPurge(layout, privateLayout));
		Assert.assertFalse(
			_layoutModelListener.isHardPurge(privateLayout, layout));
	}

	private Set<String> _contribute(Layout originalLayout, Layout layout) {
		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_layoutModelListener.contribute(
			cdnCacheTagBuilder, originalLayout, layout);

		return cdnCacheTagBuilder.build();
	}

	private Layout _mockLayout() {
		return _mockLayout(_FRIENDLY_URL, _NAME, _PARENT_LAYOUT_ID, _PRIORITY);
	}

	private Layout _mockLayout(
		String friendlyURL, String name, long parentLayoutId, int priority) {

		Layout layout = Mockito.mock(Layout.class);

		Mockito.when(
			layout.getFriendlyURL()
		).thenReturn(
			friendlyURL
		);

		Mockito.when(
			layout.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			layout.getName()
		).thenReturn(
			name
		);

		Mockito.when(
			layout.getParentLayoutId()
		).thenReturn(
			parentLayoutId
		);

		Mockito.when(
			layout.getPlid()
		).thenReturn(
			_PLID
		);

		Mockito.when(
			layout.getPriority()
		).thenReturn(
			priority
		);

		return layout;
	}

	private static final String _FRIENDLY_URL = RandomTestUtil.randomString();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final String _NAME = RandomTestUtil.randomString();

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private static final long _PARENT_LAYOUT_ID = RandomTestUtil.randomLong();

	private static final long _PLID = RandomTestUtil.randomLong();

	private static final int _PRIORITY = RandomTestUtil.randomInt();

	private final LayoutModelListener _layoutModelListener =
		new LayoutModelListener();
	private final LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService = Mockito.mock(
			LayoutPageTemplateEntryLocalService.class);

}