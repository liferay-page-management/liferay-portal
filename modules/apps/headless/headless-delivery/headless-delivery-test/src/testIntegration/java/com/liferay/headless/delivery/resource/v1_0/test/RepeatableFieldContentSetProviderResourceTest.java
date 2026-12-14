/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.headless.delivery.client.dto.v1_0.RepeatableFieldContentSetProvider;
import com.liferay.headless.delivery.client.pagination.Page;
import com.liferay.headless.delivery.client.pagination.Pagination;
import com.liferay.headless.delivery.client.resource.v1_0.RepeatableFieldContentSetProviderResource;
import com.liferay.info.collection.provider.RepeatableFieldInfoItemCollectionProvider;
import com.liferay.info.exception.NoSuchFormVariationException;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldSet;
import com.liferay.info.field.InfoFieldSetEntry;
import com.liferay.info.field.type.TextInfoFieldType;
import com.liferay.info.form.InfoForm;
import com.liferay.info.item.InfoItemFormVariation;
import com.liferay.info.item.provider.InfoItemFormVariationsProvider;
import com.liferay.info.item.provider.RepeatableFieldsInfoItemFormProvider;
import com.liferay.info.localized.InfoLocalizedValue;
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
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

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
public class RepeatableFieldContentSetProviderResourceTest
	extends BaseRepeatableFieldContentSetProviderResourceTestCase {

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
	public void testGetSiteRepeatableFieldContentSetProvidersPage()
		throws Exception {

		_testGetSiteRepeatableFieldContentSetProvidersPage();
		_testGetSiteRepeatableFieldContentSetProvidersPageWhenItemSubtypeIsFromAnotherSite();
		_testGetSiteRepeatableFieldContentSetProvidersPageWhenItemSubtypeIsInvalid();
		_testGetSiteRepeatableFieldContentSetProvidersPageWhenItemTypeHasNoFormVariations();
		_testGetSiteRepeatableFieldContentSetProvidersPageWhenItemTypeIsNotSupported();
		_testGetSiteRepeatableFieldContentSetProvidersPageWhenTitleIsNull();
		_testGetSiteRepeatableFieldContentSetProvidersPageWithSearch();
		_testGetSiteRepeatableFieldContentSetProvidersPageWithoutItemSubtype();
		_testGetSiteRepeatableFieldContentSetProvidersPageWithoutItemType();
		_testGetSiteRepeatableFieldContentSetProvidersPageWithoutRequiredItemSubtype();
		_testGetSiteRepeatableFieldContentSetProvidersPageWithoutViewPermission();
	}

	@Override
	@Test
	public void testGetSiteRepeatableFieldContentSetProvidersPageWithPagination()
		throws Exception {

		String itemSubtype = RandomTestUtil.randomString();
		String itemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(
				_getInfoField(RandomTestUtil.randomString(), true),
				_getInfoField(RandomTestUtil.randomString(), true),
				_getInfoField(RandomTestUtil.randomString(), true)),
			itemSubtype, itemType);

		Page<RepeatableFieldContentSetProvider> page1 =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), itemSubtype, itemType, null,
					Pagination.of(1, 2));

		Assert.assertEquals(3, page1.getTotalCount());

		List<RepeatableFieldContentSetProvider>
			repeatableFieldContentSetProviders1 =
				(List<RepeatableFieldContentSetProvider>)page1.getItems();

		Assert.assertEquals(
			repeatableFieldContentSetProviders1.toString(), 2,
			repeatableFieldContentSetProviders1.size());

		Page<RepeatableFieldContentSetProvider> page2 =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), itemSubtype, itemType, null,
					Pagination.of(2, 2));

		List<RepeatableFieldContentSetProvider>
			repeatableFieldContentSetProviders2 =
				(List<RepeatableFieldContentSetProvider>)page2.getItems();

		Assert.assertEquals(
			repeatableFieldContentSetProviders2.toString(), 1,
			repeatableFieldContentSetProviders2.size());
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {
			"fieldName", "itemSubtype", "itemType", "key", "title"
		};
	}

	private InfoField<?> _getInfoField(String label, boolean repeatable) {
		return InfoField.builder(
		).infoFieldType(
			TextInfoFieldType.INSTANCE
		).namespace(
			RandomTestUtil.randomString()
		).name(
			RandomTestUtil.randomString()
		).labelInfoLocalizedValue(
			InfoLocalizedValue.singleValue(label)
		).repeatable(
			repeatable
		).build();
	}

	private InfoFieldSet _getInfoFieldSet(String label) {
		return InfoFieldSet.builder(
		).labelInfoLocalizedValue(
			InfoLocalizedValue.singleValue(label)
		).name(
			RandomTestUtil.randomString()
		).build();
	}

	private void _registerRepeatableFieldsInfoItemFormProvider(
		List<InfoFieldSetEntry> infoFieldSetEntries, String itemSubtype,
		String itemType) {

		_registerService(
			InfoItemFormVariationsProvider.class,
			new TestInfoItemFormVariationsProvider(
				itemSubtype, testGroup.getGroupId()),
			itemType);
		_registerService(
			RepeatableFieldsInfoItemFormProvider.class,
			new TestRepeatableFieldsInfoItemFormProvider(
				itemSubtype, infoFieldSetEntries),
			itemType);
	}

	private <T> void _registerService(
		Class<T> clazz, T service, String itemType) {

		Bundle bundle = FrameworkUtil.getBundle(
			RepeatableFieldContentSetProviderResourceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		_serviceRegistrations.add(
			bundleContext.registerService(
				clazz, service,
				HashMapDictionaryBuilder.<String, Object>put(
					"item.class.name", itemType
				).build()));
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPage()
		throws Exception {

		String itemSubtype = RandomTestUtil.randomString();
		String itemType = RandomTestUtil.randomString();

		InfoField<?> infoField = _getInfoField(
			RandomTestUtil.randomString(), true);
		InfoFieldSet infoFieldSet = _getInfoFieldSet(
			RandomTestUtil.randomString());

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(
				infoField, _getInfoField(RandomTestUtil.randomString(), false),
				infoFieldSet),
			itemSubtype, itemType);

		Page<RepeatableFieldContentSetProvider> page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), itemSubtype, itemType, null,
					Pagination.of(1, 10));

		assertEqualsIgnoringOrder(
			Arrays.asList(
				_toRepeatableFieldContentSetProvider(
					infoField, itemSubtype, itemType),
				_toRepeatableFieldContentSetProvider(
					infoFieldSet, itemSubtype, itemType)),
			(List<RepeatableFieldContentSetProvider>)page.getItems());
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPageWhenItemSubtypeIsFromAnotherSite()
		throws Exception {

		String itemSubtype = RandomTestUtil.randomString();
		String itemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(_getInfoField(RandomTestUtil.randomString(), true)),
			itemSubtype, itemType);

		Page<RepeatableFieldContentSetProvider> page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					irrelevantGroup.getGroupId(), itemSubtype, itemType, null,
					Pagination.of(1, 10));

		Assert.assertEquals(0, page.getTotalCount());
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPageWhenItemSubtypeIsInvalid()
		throws Exception {

		String itemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(_getInfoField(RandomTestUtil.randomString(), true)),
			RandomTestUtil.randomString(), itemType);

		Page<RepeatableFieldContentSetProvider> page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), RandomTestUtil.randomString(),
					itemType, null, Pagination.of(1, 10));

		Assert.assertEquals(0, page.getTotalCount());
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPageWhenItemTypeHasNoFormVariations()
		throws Exception {

		String itemSubtype = RandomTestUtil.randomString();
		String itemType = RandomTestUtil.randomString();

		_registerService(
			RepeatableFieldsInfoItemFormProvider.class,
			new TestRepeatableFieldsInfoItemFormProvider(
				itemSubtype,
				Arrays.asList(
					_getInfoField(RandomTestUtil.randomString(), true))),
			itemType);

		Page<RepeatableFieldContentSetProvider> page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), itemSubtype, itemType, null,
					Pagination.of(1, 10));

		Assert.assertEquals(0, page.getTotalCount());
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPageWhenItemTypeIsNotSupported()
		throws Exception {

		Page<RepeatableFieldContentSetProvider> page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), null, RandomTestUtil.randomString(),
					null, Pagination.of(1, 10));

		Assert.assertEquals(0, page.getTotalCount());
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPageWhenTitleIsNull()
		throws Exception {

		String itemSubtype = RandomTestUtil.randomString();
		String itemType = RandomTestUtil.randomString();

		InfoField<?> infoField1 = _getInfoField(
			RandomTestUtil.randomString(), true);
		InfoField<?> infoField2 = InfoField.builder(
		).infoFieldType(
			TextInfoFieldType.INSTANCE
		).namespace(
			RandomTestUtil.randomString()
		).name(
			RandomTestUtil.randomString()
		).labelInfoLocalizedValue(
			InfoLocalizedValue.<String>builder(
			).build()
		).repeatable(
			true
		).build();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(infoField2, infoField1), itemSubtype, itemType);

		Page<RepeatableFieldContentSetProvider> page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), itemSubtype, itemType, null,
					Pagination.of(1, 10));

		assertEquals(
			Arrays.asList(
				_toRepeatableFieldContentSetProvider(
					infoField1, itemSubtype, itemType),
				_toRepeatableFieldContentSetProvider(
					infoField2, itemSubtype, itemType)),
			(List<RepeatableFieldContentSetProvider>)page.getItems());

		page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), itemSubtype, itemType,
					infoField1.getLabel(LocaleUtil.getDefault()),
					Pagination.of(1, 10));

		assertEquals(
			Collections.singletonList(
				_toRepeatableFieldContentSetProvider(
					infoField1, itemSubtype, itemType)),
			(List<RepeatableFieldContentSetProvider>)page.getItems());
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPageWithSearch()
		throws Exception {

		String itemSubtype = RandomTestUtil.randomString();
		String itemType = RandomTestUtil.randomString();

		String search = StringUtil.toLowerCase(RandomTestUtil.randomString());

		InfoField<?> infoField1 = _getInfoField(
			StringBundler.concat(
				"B", RandomTestUtil.randomString(),
				StringUtil.toUpperCase(search), RandomTestUtil.randomString()),
			true);
		InfoField<?> infoField2 = _getInfoField(
			StringBundler.concat(
				"a", RandomTestUtil.randomString(), search,
				RandomTestUtil.randomString()),
			true);

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(
				infoField1, infoField2,
				_getInfoField(RandomTestUtil.randomString(), true)),
			itemSubtype, itemType);

		Page<RepeatableFieldContentSetProvider> page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), itemSubtype, itemType, search,
					Pagination.of(1, 10));

		assertEquals(
			Arrays.asList(
				_toRepeatableFieldContentSetProvider(
					infoField2, itemSubtype, itemType),
				_toRepeatableFieldContentSetProvider(
					infoField1, itemSubtype, itemType)),
			(List<RepeatableFieldContentSetProvider>)page.getItems());
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPageWithoutItemSubtype()
		throws Exception {

		String itemType = RandomTestUtil.randomString();

		InfoField<?> infoField = _getInfoField(
			RandomTestUtil.randomString(), true);

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(infoField), null, itemType);

		Page<RepeatableFieldContentSetProvider> page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), null, itemType, null,
					Pagination.of(1, 10));

		assertEquals(
			Collections.singletonList(
				_toRepeatableFieldContentSetProvider(
					infoField, null, itemType)),
			(List<RepeatableFieldContentSetProvider>)page.getItems());
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPageWithoutItemType()
		throws Exception {

		com.liferay.headless.delivery.resource.v1_0.
			RepeatableFieldContentSetProviderResource.Builder builder =
				_repeatableFieldContentSetProviderResourceFactory.create();

		com.liferay.headless.delivery.resource.v1_0.
			RepeatableFieldContentSetProviderResource
				repeatableFieldContentSetProviderResource = builder.user(
					TestPropsValues.getUser()
				).build();

		try {
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), null, null, null,
					com.liferay.portal.vulcan.pagination.Pagination.of(1, 10));

			Assert.fail();
		}
		catch (BadRequestException badRequestException) {
			Assert.assertEquals(
				"Item type is null", badRequestException.getMessage());
		}
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPageWithoutRequiredItemSubtype()
		throws Exception {

		String itemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(_getInfoField(RandomTestUtil.randomString(), true)),
			RandomTestUtil.randomString(), itemType);

		Page<RepeatableFieldContentSetProvider> page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					testGroup.getGroupId(), null, itemType, null,
					Pagination.of(1, 10));

		Assert.assertEquals(0, page.getTotalCount());
	}

	private void _testGetSiteRepeatableFieldContentSetProvidersPageWithoutViewPermission()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		group.setType(GroupConstants.TYPE_SITE_PRIVATE);

		group = _groupLocalService.updateGroup(group);

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		RepeatableFieldContentSetProviderResource
			userRepeatableFieldContentSetProviderResource =
				RepeatableFieldContentSetProviderResource.builder(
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
			userRepeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPageHttpResponse(
					group.getGroupId(), null, RandomTestUtil.randomString(),
					null, Pagination.of(1, 10)));
	}

	private RepeatableFieldContentSetProvider
		_toRepeatableFieldContentSetProvider(
			InfoFieldSetEntry infoFieldSetEntry, String itemSubtype,
			String itemType) {

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider =
			new RepeatableFieldContentSetProvider();

		repeatableFieldContentSetProvider.setFieldName(
			infoFieldSetEntry.getUniqueId());
		repeatableFieldContentSetProvider.setItemSubtype(itemSubtype);
		repeatableFieldContentSetProvider.setItemType(itemType);
		repeatableFieldContentSetProvider.setKey(
			RepeatableFieldInfoItemCollectionProvider.class.getName());
		repeatableFieldContentSetProvider.setTitle(
			infoFieldSetEntry.getLabel(LocaleUtil.getDefault()));

		return repeatableFieldContentSetProvider;
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private com.liferay.headless.delivery.resource.v1_0.
		RepeatableFieldContentSetProviderResource.Factory
			_repeatableFieldContentSetProviderResourceFactory;

	private final List<ServiceRegistration<?>> _serviceRegistrations =
		new ArrayList<>();

	private static class TestInfoItemFormVariationsProvider
		implements InfoItemFormVariationsProvider<Object> {

		public TestInfoItemFormVariationsProvider(
			String formVariationKey, long groupId) {

			_formVariationKey = formVariationKey;
			_groupId = groupId;
		}

		@Override
		public Collection<InfoItemFormVariation> getInfoItemFormVariations(
			long groupId) {

			if (groupId != _groupId) {
				return Collections.emptyList();
			}

			return Collections.singletonList(
				new InfoItemFormVariation(
					groupId, _formVariationKey,
					InfoLocalizedValue.singleValue(
						RandomTestUtil.randomString())));
		}

		private final String _formVariationKey;
		private final long _groupId;

	}

	private static class TestRepeatableFieldsInfoItemFormProvider
		implements RepeatableFieldsInfoItemFormProvider<Object> {

		public TestRepeatableFieldsInfoItemFormProvider(
			String formVariationKey,
			List<InfoFieldSetEntry> infoFieldSetEntries) {

			_formVariationKey = formVariationKey;
			_infoFieldSetEntries = infoFieldSetEntries;
		}

		@Override
		public InfoForm getInfoForm() {
			return null;
		}

		@Override
		public InfoForm getRepeatableFieldsInfoForm(String formVariationKey)
			throws NoSuchFormVariationException {

			if (!Objects.equals(formVariationKey, _formVariationKey)) {
				throw new NoSuchFormVariationException(formVariationKey, null);
			}

			return InfoForm.builder(
			).infoFieldSetEntries(
				_infoFieldSetEntries
			).build();
		}

		private final String _formVariationKey;
		private final List<InfoFieldSetEntry> _infoFieldSetEntries;

	}

}