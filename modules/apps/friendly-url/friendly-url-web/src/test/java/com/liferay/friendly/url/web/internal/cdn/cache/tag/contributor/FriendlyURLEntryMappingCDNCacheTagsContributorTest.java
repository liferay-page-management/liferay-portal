/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.friendly.url.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.friendly.url.model.FriendlyURLEntryMapping;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class FriendlyURLEntryMappingCDNCacheTagsContributorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-115752")
	public void testContribute() {
		CDNCacheTagBuilder cdnCacheTagBuilder = Mockito.mock(
			CDNCacheTagBuilder.class);

		long friendlyURLEntryId = RandomTestUtil.randomLong();

		_friendlyURLEntryMappingCDNCacheTagsContributor.contribute(
			cdnCacheTagBuilder,
			_mockFriendlyURLEntryMapping(friendlyURLEntryId + 1),
			_mockFriendlyURLEntryMapping(friendlyURLEntryId));

		Mockito.verify(
			cdnCacheTagBuilder
		).add(
			_CLASS_NAME, _CLASS_PK
		);

		Mockito.verifyNoMoreInteractions(cdnCacheTagBuilder);
	}

	@Test
	@TestInfo("LPD-115752")
	public void testGetCDNPurgeMode() {
		long friendlyURLEntryId = RandomTestUtil.randomLong();

		_testGetCDNPurgeMode(CDNPurgeMode.SKIP, friendlyURLEntryId, null);
		_testGetCDNPurgeMode(
			CDNPurgeMode.SKIP, friendlyURLEntryId, friendlyURLEntryId);
		_testGetCDNPurgeMode(
			CDNPurgeMode.SOFT, friendlyURLEntryId, friendlyURLEntryId + 1);
		_testGetCDNPurgeMode(CDNPurgeMode.SKIP, null, friendlyURLEntryId);
	}

	private FriendlyURLEntryMapping _mockFriendlyURLEntryMapping(
		Long friendlyURLEntryId) {

		if (friendlyURLEntryId == null) {
			return null;
		}

		FriendlyURLEntryMapping friendlyURLEntryMapping = Mockito.mock(
			FriendlyURLEntryMapping.class);

		Mockito.when(
			friendlyURLEntryMapping.getClassName()
		).thenReturn(
			_CLASS_NAME
		);

		Mockito.when(
			friendlyURLEntryMapping.getClassPK()
		).thenReturn(
			_CLASS_PK
		);

		Mockito.when(
			friendlyURLEntryMapping.getFriendlyURLEntryId()
		).thenReturn(
			friendlyURLEntryId
		);

		return friendlyURLEntryMapping;
	}

	private void _testGetCDNPurgeMode(
		CDNPurgeMode expectedCDNPurgeMode, Long friendlyURLEntryId,
		Long originalFriendlyURLEntryId) {

		Assert.assertEquals(
			expectedCDNPurgeMode,
			_friendlyURLEntryMappingCDNCacheTagsContributor.getCDNPurgeMode(
				_mockFriendlyURLEntryMapping(friendlyURLEntryId),
				_mockFriendlyURLEntryMapping(originalFriendlyURLEntryId)));
	}

	private static final String _CLASS_NAME = RandomTestUtil.randomString();

	private static final long _CLASS_PK = RandomTestUtil.randomLong();

	private final FriendlyURLEntryMappingCDNCacheTagsContributor
		_friendlyURLEntryMappingCDNCacheTagsContributor =
			new FriendlyURLEntryMappingCDNCacheTagsContributor();

}