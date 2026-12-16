/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.admin.web.internal.cdn.cache.tag.contributor;

import com.liferay.asset.display.page.constants.AssetDisplayPageConstants;
import com.liferay.asset.display.page.model.AssetDisplayPageEntry;
import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.manager.CDNPurgeMode;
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
public class AssetDisplayPageEntryCDNCacheTagsContributorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-115752")
	public void testContribute() {
		AssetDisplayPageEntry assetDisplayPageEntry =
			_mockAssetDisplayPageEntry(
				RandomTestUtil.randomLong(),
				AssetDisplayPageConstants.TYPE_SPECIFIC);

		_testContribute(assetDisplayPageEntry, null);
		_testContribute(null, assetDisplayPageEntry);
	}

	@Test
	@TestInfo("LPD-115752")
	public void testGetCDNPurgeMode() {
		long layoutPageTemplateEntryId = RandomTestUtil.randomLong();

		AssetDisplayPageEntry assetDisplayPageEntry =
			_mockAssetDisplayPageEntry(
				layoutPageTemplateEntryId,
				AssetDisplayPageConstants.TYPE_SPECIFIC);

		_testGetCDNPurgeMode(assetDisplayPageEntry, CDNPurgeMode.SOFT, null);
		_testGetCDNPurgeMode(
			assetDisplayPageEntry, CDNPurgeMode.SKIP,
			_mockAssetDisplayPageEntry(
				layoutPageTemplateEntryId,
				AssetDisplayPageConstants.TYPE_SPECIFIC));
		_testGetCDNPurgeMode(
			assetDisplayPageEntry, CDNPurgeMode.SOFT,
			_mockAssetDisplayPageEntry(
				layoutPageTemplateEntryId + 1,
				AssetDisplayPageConstants.TYPE_SPECIFIC));
		_testGetCDNPurgeMode(
			_mockAssetDisplayPageEntry(0, AssetDisplayPageConstants.TYPE_NONE),
			CDNPurgeMode.SOFT, assetDisplayPageEntry);
		_testGetCDNPurgeMode(null, CDNPurgeMode.SOFT, assetDisplayPageEntry);
	}

	private AssetDisplayPageEntry _mockAssetDisplayPageEntry(
		long layoutPageTemplateEntryId, int type) {

		AssetDisplayPageEntry assetDisplayPageEntry = Mockito.mock(
			AssetDisplayPageEntry.class);

		Mockito.when(
			assetDisplayPageEntry.getClassName()
		).thenReturn(
			_CLASS_NAME
		);

		Mockito.when(
			assetDisplayPageEntry.getClassPK()
		).thenReturn(
			_CLASS_PK
		);

		Mockito.when(
			assetDisplayPageEntry.getLayoutPageTemplateEntryId()
		).thenReturn(
			layoutPageTemplateEntryId
		);

		Mockito.when(
			assetDisplayPageEntry.getType()
		).thenReturn(
			type
		);

		return assetDisplayPageEntry;
	}

	private void _testContribute(
		AssetDisplayPageEntry assetDisplayPageEntry,
		AssetDisplayPageEntry originalAssetDisplayPageEntry) {

		CDNCacheTagBuilder cdnCacheTagBuilder = Mockito.mock(
			CDNCacheTagBuilder.class);

		_assetDisplayPageEntryCDNCacheTagsContributor.contribute(
			cdnCacheTagBuilder, assetDisplayPageEntry,
			originalAssetDisplayPageEntry);

		Mockito.verify(
			cdnCacheTagBuilder
		).add(
			_CLASS_NAME, _CLASS_PK
		);

		Mockito.verifyNoMoreInteractions(cdnCacheTagBuilder);
	}

	private void _testGetCDNPurgeMode(
		AssetDisplayPageEntry assetDisplayPageEntry,
		CDNPurgeMode expectedCDNPurgeMode,
		AssetDisplayPageEntry originalAssetDisplayPageEntry) {

		Assert.assertEquals(
			expectedCDNPurgeMode,
			_assetDisplayPageEntryCDNCacheTagsContributor.getCDNPurgeMode(
				assetDisplayPageEntry, originalAssetDisplayPageEntry));
	}

	private static final String _CLASS_NAME = RandomTestUtil.randomString();

	private static final long _CLASS_PK = RandomTestUtil.randomLong();

	private final AssetDisplayPageEntryCDNCacheTagsContributor
		_assetDisplayPageEntryCDNCacheTagsContributor =
			new AssetDisplayPageEntryCDNCacheTagsContributor();

}