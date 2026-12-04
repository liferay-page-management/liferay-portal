/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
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
public class LayoutSetModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-115753")
	public void testContribute() {
		String themeId = RandomTestUtil.randomString();

		LayoutSet layoutSet = _mockLayoutSet(themeId);

		Set<String> cacheTags = Collections.singleton(
			_NAMESPACE + "group" + _GROUP_ID);

		Assert.assertEquals(
			cacheTags,
			_contribute(
				layoutSet, _mockLayoutSet(RandomTestUtil.randomString())));
		Assert.assertEquals(cacheTags, _contribute(layoutSet, null));

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, layoutSet));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(layoutSet, _mockLayoutSet(themeId)));

		Mockito.when(
			layoutSet.isPrivateLayout()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				layoutSet, _mockLayoutSet(RandomTestUtil.randomString())));
	}

	private Set<String> _contribute(
		LayoutSet originalLayoutSet, LayoutSet layoutSet) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_layoutSetModelListener.contribute(
			cdnCacheTagBuilder, originalLayoutSet, layoutSet);

		return cdnCacheTagBuilder.build();
	}

	private LayoutSet _mockLayoutSet(String themeId) {
		LayoutSet layoutSet = Mockito.mock(LayoutSet.class);

		Mockito.when(
			layoutSet.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			layoutSet.getModelAttributes()
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"groupId", _GROUP_ID
			).put(
				"modifiedDate", RandomTestUtil.nextDate()
			).put(
				"mvccVersion", RandomTestUtil.randomLong()
			).put(
				"themeId", themeId
			).build()
		);

		return layoutSet;
	}

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private final LayoutSetModelListener _layoutSetModelListener =
		new LayoutSetModelListener();

}