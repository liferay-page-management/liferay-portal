/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.VirtualHost;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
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
public class VirtualHostModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_virtualHostModelListener, "_layoutSetLocalService",
			_layoutSetLocalService);
	}

	@Test
	@TestInfo("LPD-115753")
	public void testContribute() {
		long groupId = RandomTestUtil.randomLong();
		long layoutSetId = RandomTestUtil.randomLong();

		_mockLayoutSet(groupId, layoutSetId, false);

		String hostname = RandomTestUtil.randomString();

		VirtualHost virtualHost = _mockVirtualHost(hostname, null, layoutSetId);

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				virtualHost, _mockVirtualHost(hostname, null, layoutSetId)));

		Set<String> cacheTags = Collections.singleton(
			_NAMESPACE + "group" + groupId);

		Assert.assertEquals(cacheTags, _contribute(null, virtualHost));
		Assert.assertEquals(cacheTags, _contribute(virtualHost, null));
		Assert.assertEquals(
			cacheTags,
			_contribute(
				virtualHost,
				_mockVirtualHost(
					hostname, RandomTestUtil.randomString(), layoutSetId)));

		long otherGroupId = RandomTestUtil.randomLong();
		long otherLayoutSetId = RandomTestUtil.randomLong();

		_mockLayoutSet(otherGroupId, otherLayoutSetId, false);

		Assert.assertEquals(
			SetUtil.fromArray(
				_NAMESPACE + "group" + groupId,
				_NAMESPACE + "group" + otherGroupId),
			_contribute(
				virtualHost,
				_mockVirtualHost(hostname, null, otherLayoutSetId)));

		long privateLayoutSetId = RandomTestUtil.randomLong();

		_mockLayoutSet(RandomTestUtil.randomLong(), privateLayoutSetId, true);

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				null, _mockVirtualHost(hostname, null, privateLayoutSetId)));

		Assert.assertEquals(
			Collections.singleton(_NAMESPACE + "company" + _COMPANY_ID),
			_contribute(null, _mockVirtualHost(hostname, null, 0)));
	}

	private Set<String> _contribute(
		VirtualHost originalVirtualHost, VirtualHost virtualHost) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_virtualHostModelListener.contribute(
			cdnCacheTagBuilder, originalVirtualHost, virtualHost);

		return cdnCacheTagBuilder.build();
	}

	private void _mockLayoutSet(
		long groupId, long layoutSetId, boolean privateLayout) {

		LayoutSet layoutSet = Mockito.mock(LayoutSet.class);

		Mockito.when(
			layoutSet.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			layoutSet.isPrivateLayout()
		).thenReturn(
			privateLayout
		);

		Mockito.when(
			_layoutSetLocalService.fetchLayoutSet(layoutSetId)
		).thenReturn(
			layoutSet
		);
	}

	private VirtualHost _mockVirtualHost(
		String hostname, String languageId, long layoutSetId) {

		VirtualHost virtualHost = Mockito.mock(VirtualHost.class);

		Mockito.when(
			virtualHost.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			virtualHost.getHostname()
		).thenReturn(
			hostname
		);

		Mockito.when(
			virtualHost.getLanguageId()
		).thenReturn(
			languageId
		);

		Mockito.when(
			virtualHost.getLayoutSetId()
		).thenReturn(
			layoutSetId
		);

		return virtualHost;
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private final LayoutSetLocalService _layoutSetLocalService = Mockito.mock(
		LayoutSetLocalService.class);
	private final VirtualHostModelListener _virtualHostModelListener =
		new VirtualHostModelListener();

}