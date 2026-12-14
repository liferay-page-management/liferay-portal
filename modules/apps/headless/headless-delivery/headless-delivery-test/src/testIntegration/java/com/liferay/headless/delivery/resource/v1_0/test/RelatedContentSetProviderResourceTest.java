/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.headless.delivery.client.dto.v1_0.RelatedContentSetProvider;
import com.liferay.headless.delivery.client.pagination.Page;
import com.liferay.headless.delivery.client.pagination.Pagination;
import com.liferay.headless.delivery.client.resource.v1_0.RelatedContentSetProviderResource;
import com.liferay.info.collection.provider.CollectionQuery;
import com.liferay.info.collection.provider.RelatedInfoItemCollectionProvider;
import com.liferay.info.collection.provider.SingleFormVariationInfoCollectionProvider;
import com.liferay.info.pagination.InfoPage;
import com.liferay.journal.model.JournalArticle;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;

import jakarta.ws.rs.BadRequestException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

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
public class RelatedContentSetProviderResourceTest
	extends BaseRelatedContentSetProviderResourceTestCase {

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
	public void testGetSiteRelatedContentSetProvidersPage() throws Exception {
		_testGetSiteRelatedContentSetProvidersPage();
		_testGetSiteRelatedContentSetProvidersPageWithAssetSourceItemType();
		_testGetSiteRelatedContentSetProvidersPageWithSearch();
		_testGetSiteRelatedContentSetProvidersPageWithoutSourceItemType();
		_testGetSiteRelatedContentSetProvidersPageWithoutViewPermission();
	}

	@Override
	@Test
	public void testGetSiteRelatedContentSetProvidersPageWithPagination()
		throws Exception {

		String sourceItemType = RandomTestUtil.randomString();

		_registerRelatedInfoItemCollectionProvider(
			true, _randomRelatedContentSetProvider(sourceItemType));
		_registerRelatedInfoItemCollectionProvider(
			true, _randomRelatedContentSetProvider(sourceItemType));
		_registerRelatedInfoItemCollectionProvider(
			true, _randomRelatedContentSetProvider(sourceItemType));

		Page<RelatedContentSetProvider> page1 =
			relatedContentSetProviderResource.
				getSiteRelatedContentSetProvidersPage(
					testGroup.getGroupId(), null, sourceItemType,
					Pagination.of(1, 2));

		Assert.assertEquals(3, page1.getTotalCount());

		List<RelatedContentSetProvider> relatedContentSetProviders1 =
			(List<RelatedContentSetProvider>)page1.getItems();

		Assert.assertEquals(
			relatedContentSetProviders1.toString(), 2,
			relatedContentSetProviders1.size());

		Page<RelatedContentSetProvider> page2 =
			relatedContentSetProviderResource.
				getSiteRelatedContentSetProvidersPage(
					testGroup.getGroupId(), null, sourceItemType,
					Pagination.of(2, 2));

		List<RelatedContentSetProvider> relatedContentSetProviders2 =
			(List<RelatedContentSetProvider>)page2.getItems();

		Assert.assertEquals(
			relatedContentSetProviders2.toString(), 1,
			relatedContentSetProviders2.size());
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {
			"itemSubtype", "itemType", "key", "sourceItemType", "title"
		};
	}

	private RelatedContentSetProvider _randomRelatedContentSetProvider(
			String sourceItemType)
		throws Exception {

		RelatedContentSetProvider relatedContentSetProvider =
			randomRelatedContentSetProvider();

		relatedContentSetProvider.setSourceItemType(sourceItemType);

		return relatedContentSetProvider;
	}

	private void _registerRelatedInfoItemCollectionProvider(
		boolean available,
		RelatedContentSetProvider relatedContentSetProvider) {

		Bundle bundle = FrameworkUtil.getBundle(
			RelatedContentSetProviderResourceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		_serviceRegistrations.add(
			bundleContext.registerService(
				RelatedInfoItemCollectionProvider.class,
				new TestRelatedInfoItemCollectionProvider(
					available, relatedContentSetProvider),
				HashMapDictionaryBuilder.<String, Object>put(
					"item.class.name",
					relatedContentSetProvider.getSourceItemType()
				).build()));
	}

	private void _testGetSiteRelatedContentSetProvidersPage() throws Exception {
		String sourceItemType = RandomTestUtil.randomString();

		RelatedContentSetProvider relatedContentSetProvider =
			_randomRelatedContentSetProvider(sourceItemType);

		_registerRelatedInfoItemCollectionProvider(
			true, relatedContentSetProvider);

		_registerRelatedInfoItemCollectionProvider(
			false, _randomRelatedContentSetProvider(sourceItemType));
		_registerRelatedInfoItemCollectionProvider(
			true,
			_randomRelatedContentSetProvider(RandomTestUtil.randomString()));

		Page<RelatedContentSetProvider> page =
			relatedContentSetProviderResource.
				getSiteRelatedContentSetProvidersPage(
					testGroup.getGroupId(), null, sourceItemType,
					Pagination.of(1, 10));

		assertEquals(
			Collections.singletonList(relatedContentSetProvider),
			(List<RelatedContentSetProvider>)page.getItems());
	}

	private void _testGetSiteRelatedContentSetProvidersPageWithAssetSourceItemType()
		throws Exception {

		RelatedContentSetProvider relatedContentSetProvider1 =
			_randomRelatedContentSetProvider(AssetEntry.class.getName());

		_registerRelatedInfoItemCollectionProvider(
			true, relatedContentSetProvider1);

		RelatedContentSetProvider relatedContentSetProvider2 =
			_randomRelatedContentSetProvider(JournalArticle.class.getName());

		_registerRelatedInfoItemCollectionProvider(
			true, relatedContentSetProvider2);

		Page<RelatedContentSetProvider> page =
			relatedContentSetProviderResource.
				getSiteRelatedContentSetProvidersPage(
					testGroup.getGroupId(), null,
					JournalArticle.class.getName(), Pagination.of(1, 500));

		List<RelatedContentSetProvider> relatedContentSetProviders =
			(List<RelatedContentSetProvider>)page.getItems();

		assertContains(relatedContentSetProvider1, relatedContentSetProviders);
		assertContains(relatedContentSetProvider2, relatedContentSetProviders);
	}

	private void _testGetSiteRelatedContentSetProvidersPageWithSearch()
		throws Exception {

		String search = StringUtil.toLowerCase(RandomTestUtil.randomString());

		String sourceItemType = RandomTestUtil.randomString();

		RelatedContentSetProvider relatedContentSetProvider1 =
			_randomRelatedContentSetProvider(sourceItemType);

		relatedContentSetProvider1.setTitle(
			StringBundler.concat(
				"B", RandomTestUtil.randomString(),
				StringUtil.toUpperCase(search), RandomTestUtil.randomString()));

		_registerRelatedInfoItemCollectionProvider(
			true, relatedContentSetProvider1);

		RelatedContentSetProvider relatedContentSetProvider2 =
			_randomRelatedContentSetProvider(sourceItemType);

		relatedContentSetProvider2.setTitle(
			StringBundler.concat(
				"a", RandomTestUtil.randomString(), search,
				RandomTestUtil.randomString()));

		_registerRelatedInfoItemCollectionProvider(
			true, relatedContentSetProvider2);

		_registerRelatedInfoItemCollectionProvider(
			true, _randomRelatedContentSetProvider(sourceItemType));

		Page<RelatedContentSetProvider> page =
			relatedContentSetProviderResource.
				getSiteRelatedContentSetProvidersPage(
					testGroup.getGroupId(), search, sourceItemType,
					Pagination.of(1, 10));

		assertEquals(
			Arrays.asList(
				relatedContentSetProvider2, relatedContentSetProvider1),
			(List<RelatedContentSetProvider>)page.getItems());
	}

	private void _testGetSiteRelatedContentSetProvidersPageWithoutSourceItemType()
		throws Exception {

		com.liferay.headless.delivery.resource.v1_0.
			RelatedContentSetProviderResource.Builder builder =
				_relatedContentSetProviderResourceFactory.create();

		com.liferay.headless.delivery.resource.v1_0.
			RelatedContentSetProviderResource
				relatedContentSetProviderResource = builder.user(
					TestPropsValues.getUser()
				).build();

		try {
			relatedContentSetProviderResource.
				getSiteRelatedContentSetProvidersPage(
					testGroup.getGroupId(), null, null,
					com.liferay.portal.vulcan.pagination.Pagination.of(1, 10));

			Assert.fail();
		}
		catch (BadRequestException badRequestException) {
			Assert.assertEquals(
				"Source item type is null", badRequestException.getMessage());
		}
	}

	private void _testGetSiteRelatedContentSetProvidersPageWithoutViewPermission()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		group.setType(GroupConstants.TYPE_SITE_PRIVATE);

		group = _groupLocalService.updateGroup(group);

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		RelatedContentSetProviderResource
			userRelatedContentSetProviderResource =
				RelatedContentSetProviderResource.builder(
				).authentication(
					user.getEmailAddress(), password
				).endpoint(
					testCompany.getVirtualHostname(),
					PortalUtil.getPortalServerPort(false), "http"
				).locale(
					LocaleUtil.getDefault()
				).build();

		assertHttpResponseStatusCode(
			404,
			userRelatedContentSetProviderResource.
				getSiteRelatedContentSetProvidersPageHttpResponse(
					group.getGroupId(), null, RandomTestUtil.randomString(),
					Pagination.of(1, 10)));
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private com.liferay.headless.delivery.resource.v1_0.
		RelatedContentSetProviderResource.Factory
			_relatedContentSetProviderResourceFactory;

	private final List<ServiceRegistration<?>> _serviceRegistrations =
		new ArrayList<>();

	private static class TestRelatedInfoItemCollectionProvider
		implements RelatedInfoItemCollectionProvider<Object, Object>,
				   SingleFormVariationInfoCollectionProvider<Object> {

		public TestRelatedInfoItemCollectionProvider(
			boolean available,
			RelatedContentSetProvider relatedContentSetProvider) {

			_available = available;
			_relatedContentSetProvider = relatedContentSetProvider;
		}

		@Override
		public InfoPage<Object> getCollectionInfoPage(
			CollectionQuery collectionQuery) {

			return null;
		}

		@Override
		public String getCollectionItemClassName() {
			return _relatedContentSetProvider.getItemType();
		}

		@Override
		public String getFormVariationKey() {
			return _relatedContentSetProvider.getItemSubtype();
		}

		@Override
		public String getKey() {
			return _relatedContentSetProvider.getKey();
		}

		@Override
		public String getLabel(Locale locale) {
			return _relatedContentSetProvider.getTitle();
		}

		@Override
		public String getSourceItemClassName() {
			return _relatedContentSetProvider.getSourceItemType();
		}

		@Override
		public boolean isAvailable() {
			return _available;
		}

		private final boolean _available;
		private final RelatedContentSetProvider _relatedContentSetProvider;

	}

}