/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.headless.delivery.client.dto.v1_0.ContentSetProvider;
import com.liferay.headless.delivery.client.pagination.Page;
import com.liferay.headless.delivery.client.pagination.Pagination;
import com.liferay.headless.delivery.client.resource.v1_0.ContentSetProviderResource;
import com.liferay.info.collection.provider.CollectionQuery;
import com.liferay.info.collection.provider.InfoCollectionProvider;
import com.liferay.info.collection.provider.SingleFormVariationInfoCollectionProvider;
import com.liferay.info.pagination.InfoPage;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Thiago Buarque
 */
@RunWith(Arquillian.class)
public class ContentSetProviderResourceTest
	extends BaseContentSetProviderResourceTestCase {

	@After
	@Override
	public void tearDown() throws Exception {
		super.tearDown();

		for (ServiceRegistration<?> serviceRegistration :
				_serviceRegistrations) {

			serviceRegistration.unregister();
		}
	}

	@Override
	@Test
	public void testGetSiteContentSetProvidersPage() throws Exception {
		super.testGetSiteContentSetProvidersPage();

		_testGetSiteContentSetProvidersPageWhenContentSetProviderIsNotAvailable();
		_testGetSiteContentSetProvidersPageWhenInfoCollectionProviderIsNotSingleFormVariation();
		_testGetSiteContentSetProvidersPageWithSearch();
		_testGetSiteContentSetProvidersPageWithServiceContextScopeGroup();
		_testGetSiteContentSetProvidersPageWithServiceContextUser();
		_testGetSiteContentSetProvidersPageWithoutViewPermission();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"itemSubtype", "itemType", "key", "title"};
	}

	@Override
	protected ContentSetProvider
			testGetSiteContentSetProvidersPage_addContentSetProvider(
				Long siteId, ContentSetProvider contentSetProvider)
		throws Exception {

		_registerInfoCollectionProvider(() -> true, contentSetProvider);

		return contentSetProvider;
	}

	@Override
	protected Long testGetSiteContentSetProvidersPage_getIrrelevantSiteId() {
		return null;
	}

	private void _assertNotContains(
		ContentSetProvider contentSetProvider,
		List<ContentSetProvider> contentSetProviders) {

		Assert.assertFalse(
			ListUtil.exists(
				contentSetProviders,
				curContentSetProvider -> equals(
					contentSetProvider, curContentSetProvider)));
	}

	private ContentSetProviderResource _getContentSetProviderResource(
		String password, User user) {

		return ContentSetProviderResource.builder(
		).authentication(
			user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	private List<ContentSetProvider> _getContentSetProviders(long siteId)
		throws Exception {

		Page<ContentSetProvider> page =
			contentSetProviderResource.getSiteContentSetProvidersPage(
				siteId, null, Pagination.of(1, 500));

		return (List<ContentSetProvider>)page.getItems();
	}

	private void _registerInfoCollectionProvider(
		BooleanSupplier availableBooleanSupplier,
		ContentSetProvider contentSetProvider) {

		_registerInfoCollectionProvider(
			new TestInfoCollectionProvider(
				availableBooleanSupplier, contentSetProvider));
	}

	private void _registerInfoCollectionProvider(
		InfoCollectionProvider<?> infoCollectionProvider) {

		Bundle bundle = FrameworkUtil.getBundle(
			ContentSetProviderResourceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		_serviceRegistrations.add(
			bundleContext.registerService(
				InfoCollectionProvider.class, infoCollectionProvider, null));
	}

	private void _testGetSiteContentSetProvidersPageWhenContentSetProviderIsNotAvailable()
		throws Exception {

		ContentSetProvider contentSetProvider = randomContentSetProvider();

		_registerInfoCollectionProvider(() -> false, contentSetProvider);

		_assertNotContains(
			contentSetProvider,
			_getContentSetProviders(testGroup.getGroupId()));
	}

	private void _testGetSiteContentSetProvidersPageWhenInfoCollectionProviderIsNotSingleFormVariation()
		throws Exception {

		ContentSetProvider contentSetProvider = randomContentSetProvider();

		contentSetProvider.setItemSubtype((String)null);

		_registerInfoCollectionProvider(
			new InfoCollectionProvider<Object>() {

				@Override
				public InfoPage<Object> getCollectionInfoPage(
					CollectionQuery collectionQuery) {

					return null;
				}

				@Override
				public String getCollectionItemClassName() {
					return contentSetProvider.getItemType();
				}

				@Override
				public String getKey() {
					return contentSetProvider.getKey();
				}

				@Override
				public String getLabel(Locale locale) {
					return contentSetProvider.getTitle();
				}

			});

		assertContains(
			contentSetProvider,
			_getContentSetProviders(testGroup.getGroupId()));
	}

	private void _testGetSiteContentSetProvidersPageWithSearch()
		throws Exception {

		String search = StringUtil.toLowerCase(RandomTestUtil.randomString());

		ContentSetProvider contentSetProvider1 = randomContentSetProvider();

		contentSetProvider1.setTitle(
			StringBundler.concat(
				"B", RandomTestUtil.randomString(),
				StringUtil.toUpperCase(search), RandomTestUtil.randomString()));

		_registerInfoCollectionProvider(() -> true, contentSetProvider1);

		ContentSetProvider contentSetProvider2 = randomContentSetProvider();

		contentSetProvider2.setTitle(
			StringBundler.concat(
				"a", RandomTestUtil.randomString(), search,
				RandomTestUtil.randomString()));

		_registerInfoCollectionProvider(() -> true, contentSetProvider2);

		_registerInfoCollectionProvider(() -> true, randomContentSetProvider());

		Page<ContentSetProvider> page =
			contentSetProviderResource.getSiteContentSetProvidersPage(
				testGroup.getGroupId(), search, Pagination.of(1, 10));

		List<ContentSetProvider> contentSetProviders = Arrays.asList(
			contentSetProvider2, contentSetProvider1);

		assertEquals(
			contentSetProviders, (List<ContentSetProvider>)page.getItems());
	}

	private void _testGetSiteContentSetProvidersPageWithServiceContextScopeGroup()
		throws Exception {

		ContentSetProvider contentSetProvider = randomContentSetProvider();

		contentSetProvider.setTitle(String.valueOf(testGroup.getGroupId()));

		_registerInfoCollectionProvider(
			new TestInfoCollectionProvider(
				() -> {
					ServiceContext serviceContext =
						ServiceContextThreadLocal.getServiceContext();

					return serviceContext.getScopeGroupId() ==
						testGroup.getGroupId();
				},
				contentSetProvider) {

				@Override
				public String getLabel(Locale locale) {
					ServiceContext serviceContext =
						ServiceContextThreadLocal.getServiceContext();

					return String.valueOf(serviceContext.getScopeGroupId());
				}

			});

		assertContains(
			contentSetProvider,
			_getContentSetProviders(testGroup.getGroupId()));
		_assertNotContains(
			contentSetProvider,
			_getContentSetProviders(irrelevantGroup.getGroupId()));
	}

	private void _testGetSiteContentSetProvidersPageWithServiceContextUser()
		throws Exception {

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		ContentSetProvider contentSetProvider = randomContentSetProvider();

		_registerInfoCollectionProvider(
			() -> {
				ServiceContext serviceContext =
					ServiceContextThreadLocal.getServiceContext();

				return serviceContext.getUserId() == user.getUserId();
			},
			contentSetProvider);

		ContentSetProviderResource userContentSetProviderResource =
			_getContentSetProviderResource(password, user);

		Page<ContentSetProvider> page =
			userContentSetProviderResource.getSiteContentSetProvidersPage(
				testGroup.getGroupId(), null, Pagination.of(1, 500));

		assertContains(
			contentSetProvider, (List<ContentSetProvider>)page.getItems());

		_assertNotContains(
			contentSetProvider,
			_getContentSetProviders(testGroup.getGroupId()));
	}

	private void _testGetSiteContentSetProvidersPageWithoutViewPermission()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		group.setType(GroupConstants.TYPE_SITE_PRIVATE);

		group = _groupLocalService.updateGroup(group);

		String password = RandomTestUtil.randomString();

		ContentSetProviderResource userContentSetProviderResource =
			_getContentSetProviderResource(
				password, UserTestUtil.addUser(testCompany, password));

		assertHttpResponseStatusCode(
			404,
			userContentSetProviderResource.
				getSiteContentSetProvidersPageHttpResponse(
					group.getGroupId(), null, Pagination.of(1, 10)));
	}

	@Inject
	private GroupLocalService _groupLocalService;

	private final List<ServiceRegistration<?>> _serviceRegistrations =
		new ArrayList<>();

	private static class TestInfoCollectionProvider
		implements SingleFormVariationInfoCollectionProvider<Object> {

		public TestInfoCollectionProvider(
			BooleanSupplier availableBooleanSupplier,
			ContentSetProvider contentSetProvider) {

			_availableBooleanSupplier = availableBooleanSupplier;
			_contentSetProvider = contentSetProvider;
		}

		@Override
		public InfoPage<Object> getCollectionInfoPage(
			CollectionQuery collectionQuery) {

			return null;
		}

		@Override
		public String getCollectionItemClassName() {
			return _contentSetProvider.getItemType();
		}

		@Override
		public String getFormVariationKey() {
			return _contentSetProvider.getItemSubtype();
		}

		@Override
		public String getKey() {
			return _contentSetProvider.getKey();
		}

		@Override
		public String getLabel(Locale locale) {
			return _contentSetProvider.getTitle();
		}

		@Override
		public boolean isAvailable() {
			return _availableBooleanSupplier.getAsBoolean();
		}

		private final BooleanSupplier _availableBooleanSupplier;
		private final ContentSetProvider _contentSetProvider;

	}

}