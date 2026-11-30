/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.purge;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.configuration.CDNSystemConfiguration;
import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNManualPurgeHelperTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_cdnManualPurgeHelper = new CDNManualPurgeHelper(
			_cdnPurgeManager, _configurationProvider, _groupLocalService,
			_groupModelResourcePermission, _layoutLocalService);

		Mockito.when(
			_cdnConfiguration.cacheTagNamespace()
		).thenReturn(
			_CACHE_TAG_NAMESPACE
		);

		Mockito.when(
			_cdnSystemConfiguration.manualPurgeScope()
		).thenReturn(
			"full"
		);

		Mockito.when(
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_cdnConfiguration
		);

		Mockito.when(
			_configurationProvider.getSystemConfiguration(
				CDNSystemConfiguration.class)
		).thenReturn(
			_cdnSystemConfiguration
		);

		Mockito.when(
			_group.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			_group.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			_groupLocalService.getGroup(_GROUP_ID)
		).thenReturn(
			_group
		);

		Mockito.when(
			_permissionChecker.isCompanyAdmin(_COMPANY_ID)
		).thenReturn(
			true
		);
	}

	@Test
	public void testIsFullManualPurgeScope() {
		Assert.assertTrue(
			CDNManualPurgeHelper.isFullManualPurgeScope(
				_configurationProvider));

		Mockito.when(
			_cdnSystemConfiguration.manualPurgeScope()
		).thenReturn(
			"page-and-site"
		);

		Assert.assertFalse(
			CDNManualPurgeHelper.isFullManualPurgeScope(
				_configurationProvider));
	}

	@Test
	public void testPurgeAll() throws Exception {
		_cdnManualPurgeHelper.purgeAll(_COMPANY_ID, _permissionChecker);

		Mockito.verify(
			_cdnPurgeManager
		).purgeAll(
			_COMPANY_ID
		);

		Mockito.when(
			_cdnSystemConfiguration.manualPurgeScope()
		).thenReturn(
			"page-and-site"
		);

		Assert.assertThrows(
			PrincipalException.class,
			() -> _cdnManualPurgeHelper.purgeAll(
				_COMPANY_ID, _permissionChecker));

		Mockito.when(
			_cdnSystemConfiguration.manualPurgeScope()
		).thenReturn(
			"full"
		);

		Mockito.when(
			_permissionChecker.isCompanyAdmin(_COMPANY_ID)
		).thenReturn(
			false
		);

		Assert.assertThrows(
			PrincipalException.MustBeCompanyAdmin.class,
			() -> _cdnManualPurgeHelper.purgeAll(
				_COMPANY_ID, _permissionChecker));

		Mockito.verify(
			_cdnPurgeManager
		).purgeAll(
			_COMPANY_ID
		);
	}

	@Test
	public void testPurgeCacheTags() throws Exception {
		String cacheTag1 = RandomTestUtil.randomString();
		String cacheTag2 = RandomTestUtil.randomString();

		_cdnManualPurgeHelper.purgeCacheTags(
			StringBundler.concat(" ", cacheTag1, " \n\n", cacheTag2, "\r\n"),
			_COMPANY_ID, _permissionChecker);

		Mockito.verify(
			_cdnPurgeManager
		).purgeCacheTags(
			_COMPANY_ID, Arrays.asList(cacheTag1, cacheTag2)
		);

		_cdnManualPurgeHelper.purgeCacheTags(
			" \n ", _COMPANY_ID, _permissionChecker);

		Mockito.when(
			_cdnSystemConfiguration.manualPurgeScope()
		).thenReturn(
			"page-and-site"
		);

		Assert.assertThrows(
			PrincipalException.class,
			() -> _cdnManualPurgeHelper.purgeCacheTags(
				cacheTag1, _COMPANY_ID, _permissionChecker));

		Mockito.when(
			_cdnSystemConfiguration.manualPurgeScope()
		).thenReturn(
			"full"
		);

		Mockito.when(
			_permissionChecker.isCompanyAdmin(_COMPANY_ID)
		).thenReturn(
			false
		);

		Assert.assertThrows(
			PrincipalException.MustBeCompanyAdmin.class,
			() -> _cdnManualPurgeHelper.purgeCacheTags(
				cacheTag1, _COMPANY_ID, _permissionChecker));

		Mockito.verify(
			_cdnPurgeManager, Mockito.only()
		).purgeCacheTags(
			Mockito.anyLong(), Mockito.anyCollection()
		);
	}

	@Test
	public void testPurgeGroup() throws Exception {
		Mockito.when(
			_cdnSystemConfiguration.manualPurgeScope()
		).thenReturn(
			"page-and-site"
		);

		_cdnManualPurgeHelper.purgeGroup(_GROUP_ID, _permissionChecker);

		Mockito.verify(
			_cdnPurgeManager
		).purgeCacheTags(
			_COMPANY_ID,
			Collections.singleton(_CACHE_TAG_NAMESPACE + "s" + _GROUP_ID)
		);

		Mockito.when(
			_group.isCompany()
		).thenReturn(
			true
		);

		_cdnManualPurgeHelper.purgeGroup(_GROUP_ID, _permissionChecker);

		Mockito.verify(
			_cdnPurgeManager
		).purgeCacheTags(
			_COMPANY_ID,
			Collections.singleton(_CACHE_TAG_NAMESPACE + "c" + _COMPANY_ID)
		);

		_mockGroupPermissionDenied();

		Assert.assertThrows(
			PrincipalException.class,
			() -> _cdnManualPurgeHelper.purgeGroup(
				_GROUP_ID, _permissionChecker));

		Mockito.verify(
			_cdnPurgeManager, Mockito.times(2)
		).purgeCacheTags(
			Mockito.anyLong(), Mockito.anyCollection()
		);
	}

	@Test
	public void testPurgeLayout() throws Exception {
		String friendlyURL = "/" + RandomTestUtil.randomString();

		Layout layout = Mockito.mock(Layout.class);

		long plid = RandomTestUtil.randomLong();

		Mockito.when(
			layout.getPlid()
		).thenReturn(
			plid
		);

		Mockito.when(
			_layoutLocalService.getFriendlyURLLayout(
				_GROUP_ID, false, friendlyURL)
		).thenReturn(
			layout
		);

		Mockito.when(
			_cdnSystemConfiguration.manualPurgeScope()
		).thenReturn(
			"page-and-site"
		);

		_cdnManualPurgeHelper.purgeLayout(
			friendlyURL, _GROUP_ID, _permissionChecker);

		Mockito.verify(
			_cdnPurgeManager
		).purgeCacheTags(
			_COMPANY_ID,
			Collections.singleton(_CACHE_TAG_NAMESPACE + "p" + plid)
		);

		_mockGroupPermissionDenied();

		Assert.assertThrows(
			PrincipalException.class,
			() -> _cdnManualPurgeHelper.purgeLayout(
				friendlyURL, _GROUP_ID, _permissionChecker));

		Mockito.verify(
			_cdnPurgeManager, Mockito.only()
		).purgeCacheTags(
			Mockito.anyLong(), Mockito.anyCollection()
		);
	}

	private void _mockGroupPermissionDenied() throws Exception {
		Mockito.doThrow(
			PrincipalException.class
		).when(
			_groupModelResourcePermission
		).check(
			_permissionChecker, _group, ActionKeys.UPDATE
		);
	}

	private static final String _CACHE_TAG_NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private CDNManualPurgeHelper _cdnManualPurgeHelper;
	private final CDNPurgeManager _cdnPurgeManager = Mockito.mock(
		CDNPurgeManager.class);
	private final CDNSystemConfiguration _cdnSystemConfiguration = Mockito.mock(
		CDNSystemConfiguration.class);
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final Group _group = Mockito.mock(Group.class);
	private final GroupLocalService _groupLocalService = Mockito.mock(
		GroupLocalService.class);
	private final ModelResourcePermission<Group> _groupModelResourcePermission =
		Mockito.mock(ModelResourcePermission.class);
	private final LayoutLocalService _layoutLocalService = Mockito.mock(
		LayoutLocalService.class);
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);

}