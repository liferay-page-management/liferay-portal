/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.purge;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.template.CDNTemplateRegistryImpl;
import com.liferay.cdn.template.CDNTemplate;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.IOException;

import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNPurgeManagerImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_cdnConfiguration.cacheTagNamespace()
		).thenReturn(
			_CACHE_TAG_NAMESPACE
		);

		Mockito.when(
			_cdnConfiguration.coalesceWindowMs()
		).thenReturn(
			_COALESCE_WINDOW_MS
		);

		Mockito.when(
			_cdnConfiguration.credential()
		).thenReturn(
			_CREDENTIAL
		);

		Mockito.when(
			_cdnConfiguration.enabled()
		).thenReturn(
			true
		);

		Mockito.when(
			_cdnConfiguration.softPurge()
		).thenReturn(
			true
		);

		Mockito.when(
			_cdnConfiguration.templateKey()
		).thenReturn(
			_TEMPLATE_KEY
		);

		Mockito.when(
			_cdnTemplate.getKey()
		).thenReturn(
			_TEMPLATE_KEY
		);

		Mockito.when(
			_cdnTemplate.getMaxCacheTagsPerRequest()
		).thenReturn(
			2
		);

		Mockito.when(
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_cdnConfiguration
		);

		Mockito.when(
			_cdnPurgeCacheTagsContributorServiceTrackerMap.getService(
				Layout.class.getName())
		).thenReturn(
			_cdnPurgeCacheTagsContributor
		);

		Mockito.when(
			_serviceTrackerMap.getService(_TEMPLATE_KEY)
		).thenReturn(
			_cdnTemplate
		);

		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-107638")
		).thenReturn(
			true
		);

		CDNTemplateRegistryImpl cdnTemplateRegistryImpl =
			new CDNTemplateRegistryImpl();

		ReflectionTestUtil.setFieldValue(
			cdnTemplateRegistryImpl, "_configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(
			cdnTemplateRegistryImpl, "_serviceTrackerMap", _serviceTrackerMap);

		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_cdnTemplateRegistry",
			cdnTemplateRegistryImpl);

		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_groupLocalService", _groupLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_scheduledExecutorService",
			_scheduledExecutorService);
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_serviceTrackerMap",
			_cdnPurgeCacheTagsContributorServiceTrackerMap);
	}

	@After
	public void tearDown() {
		_featureFlagManagerUtilMockedStatic.close();
	}

	@Test
	public void testIsEnabled() {
		Assert.assertTrue(_cdnPurgeManagerImpl.isEnabled(_COMPANY_ID));

		Mockito.when(
			_cdnConfiguration.templateKey()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Assert.assertFalse(_cdnPurgeManagerImpl.isEnabled(_COMPANY_ID));

		Mockito.when(
			_cdnConfiguration.templateKey()
		).thenReturn(
			_TEMPLATE_KEY
		);

		Mockito.when(
			_cdnConfiguration.enabled()
		).thenReturn(
			false
		);

		Assert.assertFalse(_cdnPurgeManagerImpl.isEnabled(_COMPANY_ID));

		Mockito.when(
			_cdnConfiguration.enabled()
		).thenReturn(
			true
		);

		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-107638")
		).thenReturn(
			false
		);

		Assert.assertFalse(_cdnPurgeManagerImpl.isEnabled(_COMPANY_ID));
	}

	@Test
	public void testPurge() throws Exception {
		Mockito.when(
			_cdnTemplate.purgeCacheTags(
				Mockito.any(), Mockito.eq(_cdnConfiguration),
				Mockito.eq(_CREDENTIAL), Mockito.eq(true))
		).thenReturn(
			200
		);

		long groupId = RandomTestUtil.randomLong();
		long plid = RandomTestUtil.randomLong();

		BaseModel<?> baseModel = _mockBaseModel(groupId, plid);

		BaseModel<?> originalBaseModel = Mockito.mock(BaseModel.class);

		_cdnPurgeManagerImpl.purge(originalBaseModel, baseModel);

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnPurgeCacheTagsContributor
		).contribute(
			Mockito.any(), Mockito.eq(originalBaseModel), Mockito.eq(baseModel)
		);

		Mockito.verify(
			_cdnTemplate
		).purgeCacheTags(
			Arrays.asList(_CACHE_TAG_NAMESPACE + "p" + plid), _cdnConfiguration,
			_CREDENTIAL, true
		);

		_cdnPurgeManagerImpl.purge(null, null);

		BaseModel<?> userBaseModel = Mockito.mock(BaseModel.class);

		Mockito.doReturn(
			User.class
		).when(
			userBaseModel
		).getModelClass();

		_cdnPurgeManagerImpl.purge(userBaseModel, userBaseModel);

		_cdnPurgeManagerImpl.purge(null, _mockBaseModel(groupId));

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					RandomTestUtil.randomLong())) {

			_cdnPurgeManagerImpl.purge(originalBaseModel, baseModel);
		}

		Group group = _groupLocalService.fetchGroup(groupId);

		Mockito.when(
			group.isStagingGroup()
		).thenReturn(
			true
		);

		_cdnPurgeManagerImpl.purge(baseModel, null);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	public void testPurgeAboveMaxCacheTagsPerRequest() throws Exception {
		Mockito.when(
			_cdnTemplate.purgeCacheTags(
				Mockito.any(), Mockito.eq(_cdnConfiguration),
				Mockito.eq(_CREDENTIAL), Mockito.eq(true))
		).thenReturn(
			200
		);

		long companyGroupId = RandomTestUtil.randomLong();

		BaseModel<?> companyGroupBaseModel = _mockBaseModel(
			companyGroupId, RandomTestUtil.randomLong(),
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong());

		Group companyGroup = _groupLocalService.fetchGroup(companyGroupId);

		Mockito.when(
			companyGroup.isCompany()
		).thenReturn(
			true
		);

		long depotGroupId = RandomTestUtil.randomLong();

		BaseModel<?> depotGroupBaseModel = _mockBaseModel(
			depotGroupId, RandomTestUtil.randomLong(),
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong());

		Group depotGroup = _groupLocalService.fetchGroup(depotGroupId);

		Mockito.when(
			depotGroup.isDepot()
		).thenReturn(
			true
		);

		long groupId = RandomTestUtil.randomLong();
		long plid = RandomTestUtil.randomLong();

		_cdnPurgeManagerImpl.purge(
			null,
			_mockBaseModel(
				groupId, RandomTestUtil.randomLong(),
				RandomTestUtil.randomLong(), RandomTestUtil.randomLong()));
		_cdnPurgeManagerImpl.purge(null, depotGroupBaseModel);
		_cdnPurgeManagerImpl.purge(null, companyGroupBaseModel);
		_cdnPurgeManagerImpl.purgeCacheTags(
			_COMPANY_ID, Arrays.asList("a", "b", "c"));

		long otherGroupId = RandomTestUtil.randomLong();

		_cdnPurgeManagerImpl.purge(null, _mockBaseModel(otherGroupId, plid));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnTemplate
		).purgeCacheTags(
			Arrays.asList("a", "b"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verify(
			_cdnTemplate
		).purgeCacheTags(
			Arrays.asList("c", _CACHE_TAG_NAMESPACE + "p" + plid),
			_cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verify(
			_cdnTemplate
		).purgeCacheTags(
			Arrays.asList(
				_CACHE_TAG_NAMESPACE + "s" + groupId,
				_CACHE_TAG_NAMESPACE + "c" + _COMPANY_ID),
			_cdnConfiguration, _CREDENTIAL, true
		);
	}

	@Test
	public void testPurgeAll() throws Exception {
		Mockito.when(
			_cdnTemplate.purgeAll(_cdnConfiguration, _CREDENTIAL, true)
		).thenReturn(
			200
		);

		_cdnPurgeManagerImpl.purgeCacheTags(
			_COMPANY_ID, Arrays.asList("a", "b"));
		_cdnPurgeManagerImpl.purgeAll(_COMPANY_ID);

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnTemplate
		).purgeAll(
			_cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verify(
			_cdnTemplate, Mockito.never()
		).purgeCacheTags(
			Mockito.any(), Mockito.any(), Mockito.any(), Mockito.anyBoolean()
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	public void testPurgeCacheTags() throws Exception {
		Mockito.when(
			_cdnTemplate.purgeCacheTags(
				Mockito.any(), Mockito.eq(_cdnConfiguration),
				Mockito.eq(_CREDENTIAL), Mockito.eq(true))
		).thenReturn(
			200
		);

		_cdnPurgeManagerImpl.purgeCacheTags(
			_COMPANY_ID, Arrays.asList("a", "b"));
		_cdnPurgeManagerImpl.purgeCacheTags(
			_COMPANY_ID, Arrays.asList("b", "c"));
		_cdnPurgeManagerImpl.purgeCacheTags(
			_COMPANY_ID, Collections.emptyList());

		Mockito.verifyNoInteractions(_cdnTemplate);

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnTemplate
		).purgeCacheTags(
			Arrays.asList("a", "b"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verify(
			_cdnTemplate
		).purgeCacheTags(
			Arrays.asList("c"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		_cdnPurgeManagerImpl.purgeCacheTags(_COMPANY_ID, Arrays.asList("d"));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnTemplate
		).purgeCacheTags(
			Arrays.asList("d"), _cdnConfiguration, _CREDENTIAL, true
		);
	}

	@Test
	public void testPurgeCacheTagsWithFailure() throws Exception {
		Mockito.when(
			_cdnTemplate.purgeCacheTags(
				Mockito.any(), Mockito.any(), Mockito.any(),
				Mockito.anyBoolean())
		).thenReturn(
			503
		);

		_cdnPurgeManagerImpl.purgeCacheTags(_COMPANY_ID, Arrays.asList("a"));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);
		_runScheduledRunnable(1000);
		_runScheduledRunnable(2000);
		_runScheduledRunnable(4000);

		Mockito.verify(
			_cdnTemplate, Mockito.times(4)
		).purgeCacheTags(
			Arrays.asList("a"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		Mockito.when(
			_cdnTemplate.purgeCacheTags(
				Mockito.any(), Mockito.any(), Mockito.any(),
				Mockito.anyBoolean())
		).thenThrow(
			new IOException()
		).thenReturn(
			429
		).thenReturn(
			403
		);

		_cdnPurgeManagerImpl.purgeCacheTags(_COMPANY_ID, Arrays.asList("b"));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);
		_runScheduledRunnable(1000);
		_runScheduledRunnable(2000);

		Mockito.verify(
			_cdnTemplate, Mockito.times(3)
		).purgeCacheTags(
			Arrays.asList("b"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		Mockito.when(
			_cdnTemplate.purgeCacheTags(
				Mockito.any(), Mockito.any(), Mockito.any(),
				Mockito.anyBoolean())
		).thenReturn(
			503
		);

		_cdnPurgeManagerImpl.purgeCacheTags(_COMPANY_ID, Arrays.asList("c"));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.when(
			_cdnTemplate.getKey()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		_runScheduledRunnable(1000);

		Mockito.verify(
			_cdnTemplate
		).purgeCacheTags(
			Arrays.asList("c"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	public void testPurgeCacheTagsWithFeatureFlagDisabled() {
		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-107638")
		).thenReturn(
			false
		);

		_cdnPurgeManagerImpl.purgeAll(_COMPANY_ID);
		_cdnPurgeManagerImpl.purgeCacheTags(
			_COMPANY_ID, Arrays.asList("a", "b"));

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	private BaseModel<?> _mockBaseModel(long groupId, long... plids)
		throws Exception {

		BaseModel<?> baseModel = Mockito.mock(BaseModel.class);

		Mockito.doReturn(
			Layout.class
		).when(
			baseModel
		).getModelClass();

		Mockito.doAnswer(
			invocation -> {
				CDNCacheTagBuilder cdnCacheTagBuilder = invocation.getArgument(
					0);

				for (long plid : plids) {
					cdnCacheTagBuilder.add(Layout.class.getName(), plid);
				}

				return null;
			}
		).when(
			_cdnPurgeCacheTagsContributor
		).contribute(
			Mockito.any(), Mockito.any(), Mockito.eq(baseModel)
		);

		Mockito.when(
			_cdnPurgeCacheTagsContributor.getCompanyId(baseModel)
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			_cdnPurgeCacheTagsContributor.getGroupId(baseModel)
		).thenReturn(
			groupId
		);

		Mockito.when(
			_groupLocalService.fetchGroup(groupId)
		).thenReturn(
			Mockito.mock(Group.class)
		);

		return baseModel;
	}

	private void _runScheduledRunnable(long delay) {
		ArgumentCaptor<Runnable> argumentCaptor = ArgumentCaptor.forClass(
			Runnable.class);

		Mockito.verify(
			_scheduledExecutorService
		).schedule(
			argumentCaptor.capture(), Mockito.eq(delay),
			Mockito.eq(TimeUnit.MILLISECONDS)
		);

		Mockito.clearInvocations(_scheduledExecutorService);

		Runnable runnable = argumentCaptor.getValue();

		runnable.run();
	}

	private static final String _CACHE_TAG_NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _COALESCE_WINDOW_MS = RandomTestUtil.randomLong();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _CREDENTIAL = RandomTestUtil.randomString();

	private static final String _TEMPLATE_KEY = RandomTestUtil.randomString();

	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final CDNPurgeCacheTagsContributor<BaseModel<?>>
		_cdnPurgeCacheTagsContributor = Mockito.mock(
			CDNPurgeCacheTagsContributor.class);
	private final ServiceTrackerMap
		<String, CDNPurgeCacheTagsContributor<BaseModel<?>>>
			_cdnPurgeCacheTagsContributorServiceTrackerMap = Mockito.mock(
				ServiceTrackerMap.class);
	private final CDNPurgeManagerImpl _cdnPurgeManagerImpl =
		new CDNPurgeManagerImpl();
	private final CDNTemplate _cdnTemplate = Mockito.mock(CDNTemplate.class);
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final MockedStatic<FeatureFlagManagerUtil>
		_featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
			FeatureFlagManagerUtil.class);
	private final GroupLocalService _groupLocalService = Mockito.mock(
		GroupLocalService.class);
	private final ScheduledExecutorService _scheduledExecutorService =
		Mockito.mock(ScheduledExecutorService.class);
	private final ServiceTrackerMap<String, CDNTemplate> _serviceTrackerMap =
		Mockito.mock(ServiceTrackerMap.class);

}