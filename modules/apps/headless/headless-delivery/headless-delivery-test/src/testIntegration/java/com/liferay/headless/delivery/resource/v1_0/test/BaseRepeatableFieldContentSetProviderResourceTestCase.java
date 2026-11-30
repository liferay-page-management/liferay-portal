/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.resource.v1_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.delivery.client.dto.v1_0.Field;
import com.liferay.headless.delivery.client.dto.v1_0.RepeatableFieldContentSetProvider;
import com.liferay.headless.delivery.client.http.HttpInvoker;
import com.liferay.headless.delivery.client.pagination.Page;
import com.liferay.headless.delivery.client.pagination.Pagination;
import com.liferay.headless.delivery.client.resource.v1_0.RepeatableFieldContentSetProviderResource;
import com.liferay.headless.delivery.client.serdes.v1_0.RepeatableFieldContentSetProviderSerDes;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.JAXRSWhiteboardTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.resource.EntityModelResource;

import jakarta.annotation.Generated;

import jakarta.ws.rs.core.MultivaluedHashMap;

import java.lang.reflect.Method;

import java.text.Format;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Javier Gamarra
 * @generated
 */
@Generated("")
public abstract class BaseRepeatableFieldContentSetProviderResourceTestCase {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		_format = FastDateFormatFactoryUtil.getSimpleDateFormat(
			"yyyy-MM-dd'T'HH:mm:ss'Z'");

		JAXRSWhiteboardTestUtil.ensureReady();
	}

	@Before
	public void setUp() throws Exception {
		irrelevantGroup = GroupTestUtil.addGroup();
		testGroup = GroupTestUtil.addGroup();

		testCompany = CompanyLocalServiceUtil.getCompany(
			testGroup.getCompanyId());

		_repeatableFieldContentSetProviderResource.setContextCompany(
			testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		repeatableFieldContentSetProviderResource =
			RepeatableFieldContentSetProviderResource.builder(
			).authentication(
				_testCompanyAdminUser.getEmailAddress(),
				PropsValues.DEFAULT_ADMIN_PASSWORD
			).endpoint(
				testCompany.getVirtualHostname(),
				PortalUtil.getPortalServerPort(false), "http"
			).locale(
				LocaleUtil.getDefault()
			).build();
	}

	@After
	public void tearDown() throws Exception {
		GroupTestUtil.deleteGroup(irrelevantGroup);
		GroupTestUtil.deleteGroup(testGroup);
	}

	@Test
	public void testClientSerDesToDTO() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider1 =
			randomRepeatableFieldContentSetProvider();

		String json = objectMapper.writeValueAsString(
			repeatableFieldContentSetProvider1);

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider2 =
			RepeatableFieldContentSetProviderSerDes.toDTO(json);

		Assert.assertTrue(
			equals(
				repeatableFieldContentSetProvider1,
				repeatableFieldContentSetProvider2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider =
			randomRepeatableFieldContentSetProvider();

		String json1 = objectMapper.writeValueAsString(
			repeatableFieldContentSetProvider);
		String json2 = RepeatableFieldContentSetProviderSerDes.toJSON(
			repeatableFieldContentSetProvider);

		Assert.assertEquals(
			objectMapper.readTree(json1), objectMapper.readTree(json2));
	}

	protected ObjectMapper getClientSerDesObjectMapper() {
		return new ObjectMapper() {
			{
				configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true);
				configure(
					SerializationFeature.WRITE_ENUMS_USING_TO_STRING, true);
				enable(SerializationFeature.INDENT_OUTPUT);
				setDateFormat(new ISO8601DateFormat());
				setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
				setSerializationInclusion(JsonInclude.Include.NON_NULL);
				setVisibility(
					PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
				setVisibility(
					PropertyAccessor.GETTER, JsonAutoDetect.Visibility.NONE);
			}
		};
	}

	@Test
	public void testEscapeRegexInStringFields() throws Exception {
		String regex = "^[0-9]+(\\.[0-9]{1,2})\"?";

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider =
			randomRepeatableFieldContentSetProvider();

		repeatableFieldContentSetProvider.setFieldName(regex);
		repeatableFieldContentSetProvider.setItemSubtype(regex);
		repeatableFieldContentSetProvider.setItemType(regex);
		repeatableFieldContentSetProvider.setKey(regex);
		repeatableFieldContentSetProvider.setTitle(regex);

		String json = RepeatableFieldContentSetProviderSerDes.toJSON(
			repeatableFieldContentSetProvider);

		Assert.assertFalse(json.contains(regex));

		repeatableFieldContentSetProvider =
			RepeatableFieldContentSetProviderSerDes.toDTO(json);

		Assert.assertEquals(
			regex, repeatableFieldContentSetProvider.getFieldName());
		Assert.assertEquals(
			regex, repeatableFieldContentSetProvider.getItemSubtype());
		Assert.assertEquals(
			regex, repeatableFieldContentSetProvider.getItemType());
		Assert.assertEquals(regex, repeatableFieldContentSetProvider.getKey());
		Assert.assertEquals(
			regex, repeatableFieldContentSetProvider.getTitle());
	}

	@Test
	public void testGetSiteRepeatableFieldContentSetProvidersPage()
		throws Exception {

		Long siteId =
			testGetSiteRepeatableFieldContentSetProvidersPage_getSiteId();
		Long irrelevantSiteId =
			testGetSiteRepeatableFieldContentSetProvidersPage_getIrrelevantSiteId();

		Page<RepeatableFieldContentSetProvider> page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					siteId, RandomTestUtil.randomString(),
					RandomTestUtil.randomString(), null, Pagination.of(1, 10));

		long totalCount = page.getTotalCount();

		if (irrelevantSiteId != null) {
			RepeatableFieldContentSetProvider
				irrelevantRepeatableFieldContentSetProvider =
					testGetSiteRepeatableFieldContentSetProvidersPage_addRepeatableFieldContentSetProvider(
						irrelevantSiteId,
						randomIrrelevantRepeatableFieldContentSetProvider());

			page =
				repeatableFieldContentSetProviderResource.
					getSiteRepeatableFieldContentSetProvidersPage(
						irrelevantSiteId, null, null, null,
						Pagination.of(1, (int)totalCount + 1));

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantRepeatableFieldContentSetProvider,
				(List<RepeatableFieldContentSetProvider>)page.getItems());
			assertValid(
				page,
				testGetSiteRepeatableFieldContentSetProvidersPage_getExpectedActions(
					irrelevantSiteId));
		}

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider1 =
			testGetSiteRepeatableFieldContentSetProvidersPage_addRepeatableFieldContentSetProvider(
				siteId, randomRepeatableFieldContentSetProvider());

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider2 =
			testGetSiteRepeatableFieldContentSetProvidersPage_addRepeatableFieldContentSetProvider(
				siteId, randomRepeatableFieldContentSetProvider());

		page =
			repeatableFieldContentSetProviderResource.
				getSiteRepeatableFieldContentSetProvidersPage(
					siteId, null, null, null,
					Pagination.of(1, (int)totalCount + 2));

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			repeatableFieldContentSetProvider1,
			(List<RepeatableFieldContentSetProvider>)page.getItems());
		assertContains(
			repeatableFieldContentSetProvider2,
			(List<RepeatableFieldContentSetProvider>)page.getItems());
		assertValid(
			page,
			testGetSiteRepeatableFieldContentSetProvidersPage_getExpectedActions(
				siteId));
	}

	protected Map<String, Map<String, String>>
			testGetSiteRepeatableFieldContentSetProvidersPage_getExpectedActions(
				Long siteId)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetSiteRepeatableFieldContentSetProvidersPageWithPagination()
		throws Exception {

		Long siteId =
			testGetSiteRepeatableFieldContentSetProvidersPage_getSiteId();

		Page<RepeatableFieldContentSetProvider>
			repeatableFieldContentSetProvidersPage =
				repeatableFieldContentSetProviderResource.
					getSiteRepeatableFieldContentSetProvidersPage(
						siteId, null, null, null, null);

		int totalCount = GetterUtil.getInteger(
			repeatableFieldContentSetProvidersPage.getTotalCount());

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider1 =
			testGetSiteRepeatableFieldContentSetProvidersPage_addRepeatableFieldContentSetProvider(
				siteId, randomRepeatableFieldContentSetProvider());

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider2 =
			testGetSiteRepeatableFieldContentSetProvidersPage_addRepeatableFieldContentSetProvider(
				siteId, randomRepeatableFieldContentSetProvider());

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider3 =
			testGetSiteRepeatableFieldContentSetProvidersPage_addRepeatableFieldContentSetProvider(
				siteId, randomRepeatableFieldContentSetProvider());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<RepeatableFieldContentSetProvider> page1 =
				repeatableFieldContentSetProviderResource.
					getSiteRepeatableFieldContentSetProvidersPage(
						siteId, null, null, null,
						Pagination.of(
							(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
							pageSizeLimit));

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				repeatableFieldContentSetProvider1,
				(List<RepeatableFieldContentSetProvider>)page1.getItems());

			Page<RepeatableFieldContentSetProvider> page2 =
				repeatableFieldContentSetProviderResource.
					getSiteRepeatableFieldContentSetProvidersPage(
						siteId, null, null, null,
						Pagination.of(
							(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
							pageSizeLimit));

			assertContains(
				repeatableFieldContentSetProvider2,
				(List<RepeatableFieldContentSetProvider>)page2.getItems());

			Page<RepeatableFieldContentSetProvider> page3 =
				repeatableFieldContentSetProviderResource.
					getSiteRepeatableFieldContentSetProvidersPage(
						siteId, null, null, null,
						Pagination.of(
							(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
							pageSizeLimit));

			assertContains(
				repeatableFieldContentSetProvider3,
				(List<RepeatableFieldContentSetProvider>)page3.getItems());
		}
		else {
			Page<RepeatableFieldContentSetProvider> page1 =
				repeatableFieldContentSetProviderResource.
					getSiteRepeatableFieldContentSetProvidersPage(
						siteId, null, null, null,
						Pagination.of(1, totalCount + 2));

			List<RepeatableFieldContentSetProvider>
				repeatableFieldContentSetProviders1 =
					(List<RepeatableFieldContentSetProvider>)page1.getItems();

			Assert.assertEquals(
				repeatableFieldContentSetProviders1.toString(), totalCount + 2,
				repeatableFieldContentSetProviders1.size());

			Page<RepeatableFieldContentSetProvider> page2 =
				repeatableFieldContentSetProviderResource.
					getSiteRepeatableFieldContentSetProvidersPage(
						siteId, null, null, null,
						Pagination.of(2, totalCount + 2));

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<RepeatableFieldContentSetProvider>
				repeatableFieldContentSetProviders2 =
					(List<RepeatableFieldContentSetProvider>)page2.getItems();

			Assert.assertEquals(
				repeatableFieldContentSetProviders2.toString(), 1,
				repeatableFieldContentSetProviders2.size());

			Page<RepeatableFieldContentSetProvider> page3 =
				repeatableFieldContentSetProviderResource.
					getSiteRepeatableFieldContentSetProvidersPage(
						siteId, null, null, null,
						Pagination.of(1, (int)totalCount + 3));

			assertContains(
				repeatableFieldContentSetProvider1,
				(List<RepeatableFieldContentSetProvider>)page3.getItems());
			assertContains(
				repeatableFieldContentSetProvider2,
				(List<RepeatableFieldContentSetProvider>)page3.getItems());
			assertContains(
				repeatableFieldContentSetProvider3,
				(List<RepeatableFieldContentSetProvider>)page3.getItems());
		}
	}

	protected RepeatableFieldContentSetProvider
			testGetSiteRepeatableFieldContentSetProvidersPage_addRepeatableFieldContentSetProvider(
				Long siteId,
				RepeatableFieldContentSetProvider
					repeatableFieldContentSetProvider)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected Long testGetSiteRepeatableFieldContentSetProvidersPage_getSiteId()
		throws Exception {

		return testGroup.getGroupId();
	}

	protected Long
			testGetSiteRepeatableFieldContentSetProvidersPage_getIrrelevantSiteId()
		throws Exception {

		return irrelevantGroup.getGroupId();
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		Assert.assertTrue(true);
	}

	protected void assertContains(
		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider,
		List<RepeatableFieldContentSetProvider>
			repeatableFieldContentSetProviders) {

		boolean contains = false;

		for (RepeatableFieldContentSetProvider item :
				repeatableFieldContentSetProviders) {

			if (equals(repeatableFieldContentSetProvider, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			repeatableFieldContentSetProviders + " does not contain " +
				repeatableFieldContentSetProvider,
			contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider1,
		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider2) {

		Assert.assertTrue(
			repeatableFieldContentSetProvider1 + " does not equal " +
				repeatableFieldContentSetProvider2,
			equals(
				repeatableFieldContentSetProvider1,
				repeatableFieldContentSetProvider2));
	}

	protected void assertEquals(
		List<RepeatableFieldContentSetProvider>
			repeatableFieldContentSetProviders1,
		List<RepeatableFieldContentSetProvider>
			repeatableFieldContentSetProviders2) {

		Assert.assertEquals(
			repeatableFieldContentSetProviders1.size(),
			repeatableFieldContentSetProviders2.size());

		for (int i = 0; i < repeatableFieldContentSetProviders1.size(); i++) {
			RepeatableFieldContentSetProvider
				repeatableFieldContentSetProvider1 =
					repeatableFieldContentSetProviders1.get(i);
			RepeatableFieldContentSetProvider
				repeatableFieldContentSetProvider2 =
					repeatableFieldContentSetProviders2.get(i);

			assertEquals(
				repeatableFieldContentSetProvider1,
				repeatableFieldContentSetProvider2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<RepeatableFieldContentSetProvider>
			repeatableFieldContentSetProviders1,
		List<RepeatableFieldContentSetProvider>
			repeatableFieldContentSetProviders2) {

		Assert.assertEquals(
			repeatableFieldContentSetProviders1.size(),
			repeatableFieldContentSetProviders2.size());

		for (RepeatableFieldContentSetProvider
				repeatableFieldContentSetProvider1 :
					repeatableFieldContentSetProviders1) {

			boolean contains = false;

			for (RepeatableFieldContentSetProvider
					repeatableFieldContentSetProvider2 :
						repeatableFieldContentSetProviders2) {

				if (equals(
						repeatableFieldContentSetProvider1,
						repeatableFieldContentSetProvider2)) {

					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				repeatableFieldContentSetProviders2 + " does not contain " +
					repeatableFieldContentSetProvider1,
				contains);
		}
	}

	protected void assertValid(
			RepeatableFieldContentSetProvider repeatableFieldContentSetProvider)
		throws Exception {

		boolean valid = true;

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("fieldName", additionalAssertFieldName)) {
				if (repeatableFieldContentSetProvider.getFieldName() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("itemSubtype", additionalAssertFieldName)) {
				if (repeatableFieldContentSetProvider.getItemSubtype() ==
						null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals("itemType", additionalAssertFieldName)) {
				if (repeatableFieldContentSetProvider.getItemType() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("key", additionalAssertFieldName)) {
				if (repeatableFieldContentSetProvider.getKey() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("title", additionalAssertFieldName)) {
				if (repeatableFieldContentSetProvider.getTitle() == null) {
					valid = false;
				}

				continue;
			}

			throw new IllegalArgumentException(
				"Invalid additional assert field name " +
					additionalAssertFieldName);
		}

		Assert.assertTrue(valid);
	}

	protected void assertValid(Page<RepeatableFieldContentSetProvider> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<RepeatableFieldContentSetProvider> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<RepeatableFieldContentSetProvider>
			repeatableFieldContentSetProviders = page.getItems();

		int size = repeatableFieldContentSetProviders.size();

		if ((page.getLastPage() > 0) && (page.getPage() > 0) &&
			(page.getPageSize() > 0) && (page.getTotalCount() > 0) &&
			(size > 0)) {

			valid = true;
		}

		Assert.assertTrue(valid);

		assertValid(page.getActions(), expectedActions);
	}

	protected void assertValid(
		Map<String, Map<String, String>> actions1,
		Map<String, Map<String, String>> actions2) {

		for (String key : actions2.keySet()) {
			Map action = actions1.get(key);

			Assert.assertNotNull(key + " does not contain an action", action);

			Map<String, String> expectedAction = actions2.get(key);

			Assert.assertEquals(
				expectedAction.get("method"), action.get("method"));
			Assert.assertEquals(expectedAction.get("href"), action.get("href"));
		}
	}

	protected String[] getAdditionalAssertFieldNames() {
		return new String[0];
	}

	protected List<GraphQLField> getGraphQLFields() throws Exception {
		List<GraphQLField> graphQLFields = new ArrayList<>();

		for (java.lang.reflect.Field field :
				getDeclaredFields(
					com.liferay.headless.delivery.dto.v1_0.
						RepeatableFieldContentSetProvider.class)) {

			if (!ArrayUtil.contains(
					getAdditionalAssertFieldNames(), field.getName())) {

				continue;
			}

			graphQLFields.addAll(getGraphQLFields(field));
		}

		return graphQLFields;
	}

	protected List<GraphQLField> getGraphQLFields(
			java.lang.reflect.Field... fields)
		throws Exception {

		List<GraphQLField> graphQLFields = new ArrayList<>();

		for (java.lang.reflect.Field field : fields) {
			com.liferay.portal.vulcan.graphql.annotation.GraphQLField
				vulcanGraphQLField = field.getAnnotation(
					com.liferay.portal.vulcan.graphql.annotation.GraphQLField.
						class);

			if (vulcanGraphQLField != null) {
				Class<?> clazz = field.getType();

				if (clazz.isArray()) {
					clazz = clazz.getComponentType();
				}

				List<GraphQLField> childrenGraphQLFields = getGraphQLFields(
					getDeclaredFields(clazz));

				graphQLFields.add(
					new GraphQLField(field.getName(), childrenGraphQLFields));
			}
		}

		return graphQLFields;
	}

	protected String[] getIgnoredEntityFieldNames() {
		return new String[0];
	}

	protected boolean equals(
		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider1,
		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider2) {

		if (repeatableFieldContentSetProvider1 ==
				repeatableFieldContentSetProvider2) {

			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("fieldName", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						repeatableFieldContentSetProvider1.getFieldName(),
						repeatableFieldContentSetProvider2.getFieldName())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("itemSubtype", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						repeatableFieldContentSetProvider1.getItemSubtype(),
						repeatableFieldContentSetProvider2.getItemSubtype())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("itemType", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						repeatableFieldContentSetProvider1.getItemType(),
						repeatableFieldContentSetProvider2.getItemType())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("key", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						repeatableFieldContentSetProvider1.getKey(),
						repeatableFieldContentSetProvider2.getKey())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("title", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						repeatableFieldContentSetProvider1.getTitle(),
						repeatableFieldContentSetProvider2.getTitle())) {

					return false;
				}

				continue;
			}

			throw new IllegalArgumentException(
				"Invalid additional assert field name " +
					additionalAssertFieldName);
		}

		return true;
	}

	protected boolean equals(
		Map<String, Object> map1, Map<String, Object> map2) {

		if (Objects.equals(map1.keySet(), map2.keySet())) {
			for (Map.Entry<String, Object> entry : map1.entrySet()) {
				if (entry.getValue() instanceof Map) {
					if (!equals(
							(Map)entry.getValue(),
							(Map)map2.get(entry.getKey()))) {

						return false;
					}
				}
				else if (!Objects.deepEquals(
							entry.getValue(), map2.get(entry.getKey()))) {

					return false;
				}
			}

			return true;
		}

		return false;
	}

	protected java.lang.reflect.Field[] getDeclaredFields(Class clazz)
		throws Exception {

		if (clazz.getClassLoader() == null) {
			return new java.lang.reflect.Field[0];
		}

		return TransformUtil.transform(
			ReflectionUtil.getDeclaredFields(clazz),
			field -> {
				if (field.isSynthetic()) {
					return null;
				}

				return field;
			},
			java.lang.reflect.Field.class);
	}

	protected java.util.Collection<EntityField> getEntityFields()
		throws Exception {

		if (!(_repeatableFieldContentSetProviderResource instanceof
				EntityModelResource)) {

			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_repeatableFieldContentSetProviderResource;

		EntityModel entityModel = entityModelResource.getEntityModel(
			new MultivaluedHashMap());

		if (entityModel == null) {
			return Collections.emptyList();
		}

		Map<String, EntityField> entityFieldsMap =
			entityModel.getEntityFieldsMap();

		return entityFieldsMap.values();
	}

	protected List<EntityField> getEntityFields(EntityField.Type type)
		throws Exception {

		return TransformUtil.transform(
			getEntityFields(),
			entityField -> {
				if (!Objects.equals(entityField.getType(), type) ||
					ArrayUtil.contains(
						getIgnoredEntityFieldNames(), entityField.getName())) {

					return null;
				}

				return entityField;
			});
	}

	protected String getFilterString(
		EntityField entityField, String operator,
		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider) {

		StringBundler sb = new StringBundler();

		String entityFieldName = entityField.getName();

		sb.append(entityFieldName);

		sb.append(" ");
		sb.append(operator);
		sb.append(" ");

		if (entityFieldName.equals("fieldName")) {
			Object object = repeatableFieldContentSetProvider.getFieldName();

			String value = String.valueOf(object);

			if (operator.equals("contains")) {
				sb = new StringBundler();

				sb.append("contains(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 2)) {
					sb.append(value.substring(1, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else if (operator.equals("startswith")) {
				sb = new StringBundler();

				sb.append("startswith(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 1)) {
					sb.append(value.substring(0, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else {
				sb.append("'");
				sb.append(value);
				sb.append("'");
			}

			return sb.toString();
		}

		if (entityFieldName.equals("itemSubtype")) {
			Object object = repeatableFieldContentSetProvider.getItemSubtype();

			String value = String.valueOf(object);

			if (operator.equals("contains")) {
				sb = new StringBundler();

				sb.append("contains(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 2)) {
					sb.append(value.substring(1, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else if (operator.equals("startswith")) {
				sb = new StringBundler();

				sb.append("startswith(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 1)) {
					sb.append(value.substring(0, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else {
				sb.append("'");
				sb.append(value);
				sb.append("'");
			}

			return sb.toString();
		}

		if (entityFieldName.equals("itemType")) {
			Object object = repeatableFieldContentSetProvider.getItemType();

			String value = String.valueOf(object);

			if (operator.equals("contains")) {
				sb = new StringBundler();

				sb.append("contains(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 2)) {
					sb.append(value.substring(1, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else if (operator.equals("startswith")) {
				sb = new StringBundler();

				sb.append("startswith(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 1)) {
					sb.append(value.substring(0, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else {
				sb.append("'");
				sb.append(value);
				sb.append("'");
			}

			return sb.toString();
		}

		if (entityFieldName.equals("key")) {
			Object object = repeatableFieldContentSetProvider.getKey();

			String value = String.valueOf(object);

			if (operator.equals("contains")) {
				sb = new StringBundler();

				sb.append("contains(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 2)) {
					sb.append(value.substring(1, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else if (operator.equals("startswith")) {
				sb = new StringBundler();

				sb.append("startswith(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 1)) {
					sb.append(value.substring(0, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else {
				sb.append("'");
				sb.append(value);
				sb.append("'");
			}

			return sb.toString();
		}

		if (entityFieldName.equals("title")) {
			Object object = repeatableFieldContentSetProvider.getTitle();

			String value = String.valueOf(object);

			if (operator.equals("contains")) {
				sb = new StringBundler();

				sb.append("contains(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 2)) {
					sb.append(value.substring(1, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else if (operator.equals("startswith")) {
				sb = new StringBundler();

				sb.append("startswith(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 1)) {
					sb.append(value.substring(0, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else {
				sb.append("'");
				sb.append(value);
				sb.append("'");
			}

			return sb.toString();
		}

		throw new IllegalArgumentException(
			"Invalid entity field " + entityFieldName);
	}

	protected String invoke(String query) throws Exception {
		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		httpInvoker.body(
			JSONUtil.put(
				"query", query
			).toString(),
			"application/json");
		httpInvoker.httpMethod(HttpInvoker.HttpMethod.POST);
		httpInvoker.path(
			"http://localhost:" + PortalUtil.getPortalServerPort(false) +
				"/o/graphql");
		httpInvoker.userNameAndPassword(
			"test@liferay.com:" + PropsValues.DEFAULT_ADMIN_PASSWORD);

		HttpInvoker.HttpResponse httpResponse = httpInvoker.invoke();

		return httpResponse.getContent();
	}

	protected JSONObject invokeGraphQLMutation(GraphQLField graphQLField)
		throws Exception {

		GraphQLField mutationGraphQLField = new GraphQLField(
			"mutation", graphQLField);

		return JSONFactoryUtil.createJSONObject(
			invoke(mutationGraphQLField.toString()));
	}

	protected JSONObject invokeGraphQLQuery(GraphQLField graphQLField)
		throws Exception {

		GraphQLField queryGraphQLField = new GraphQLField(
			"query", graphQLField);

		return JSONFactoryUtil.createJSONObject(
			invoke(queryGraphQLField.toString()));
	}

	protected RepeatableFieldContentSetProvider
			randomRepeatableFieldContentSetProvider()
		throws Exception {

		return new RepeatableFieldContentSetProvider() {
			{
				fieldName = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				itemSubtype = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				itemType = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				key = StringUtil.toLowerCase(RandomTestUtil.randomString());
				title = StringUtil.toLowerCase(RandomTestUtil.randomString());
			}
		};
	}

	protected RepeatableFieldContentSetProvider
			randomIrrelevantRepeatableFieldContentSetProvider()
		throws Exception {

		RepeatableFieldContentSetProvider
			randomIrrelevantRepeatableFieldContentSetProvider =
				randomRepeatableFieldContentSetProvider();

		return randomIrrelevantRepeatableFieldContentSetProvider;
	}

	protected RepeatableFieldContentSetProvider
			randomPatchRepeatableFieldContentSetProvider()
		throws Exception {

		return randomRepeatableFieldContentSetProvider();
	}

	protected RepeatableFieldContentSetProviderResource
		repeatableFieldContentSetProviderResource;
	protected com.liferay.portal.kernel.model.Group irrelevantGroup;
	protected com.liferay.portal.kernel.model.Company testCompany;
	protected com.liferay.portal.kernel.model.Group testGroup;

	protected static class BeanTestUtil {

		public static void copyProperties(Object source, Object target)
			throws Exception {

			Class<?> sourceClass = source.getClass();

			Class<?> targetClass = target.getClass();

			for (java.lang.reflect.Field field :
					_getAllDeclaredFields(sourceClass)) {

				if (field.isSynthetic()) {
					continue;
				}

				Method getMethod = _getMethod(
					sourceClass, field.getName(), "get");

				try {
					Method setMethod = _getMethod(
						targetClass, field.getName(), "set",
						getMethod.getReturnType());

					setMethod.invoke(target, getMethod.invoke(source));
				}
				catch (Exception e) {
					continue;
				}
			}
		}

		public static boolean hasProperty(Object bean, String name) {
			Method setMethod = _getMethod(
				bean.getClass(), "set" + StringUtil.upperCaseFirstLetter(name));

			if (setMethod != null) {
				return true;
			}

			return false;
		}

		public static void setProperty(Object bean, String name, Object value)
			throws Exception {

			Class<?> clazz = bean.getClass();

			Method setMethod = _getMethod(
				clazz, "set" + StringUtil.upperCaseFirstLetter(name));

			if (setMethod == null) {
				throw new NoSuchMethodException();
			}

			Class<?>[] parameterTypes = setMethod.getParameterTypes();

			setMethod.invoke(bean, _translateValue(parameterTypes[0], value));
		}

		private static List<java.lang.reflect.Field> _getAllDeclaredFields(
			Class<?> clazz) {

			List<java.lang.reflect.Field> fields = new ArrayList<>();

			while ((clazz != null) && (clazz != Object.class)) {
				for (java.lang.reflect.Field field :
						clazz.getDeclaredFields()) {

					fields.add(field);
				}

				clazz = clazz.getSuperclass();
			}

			return fields;
		}

		private static Method _getMethod(Class<?> clazz, String name) {
			for (Method method : clazz.getMethods()) {
				if (name.equals(method.getName()) &&
					(method.getParameterCount() == 1) &&
					_parameterTypes.contains(method.getParameterTypes()[0])) {

					return method;
				}
			}

			return null;
		}

		private static Method _getMethod(
				Class<?> clazz, String fieldName, String prefix,
				Class<?>... parameterTypes)
			throws Exception {

			return clazz.getMethod(
				prefix + StringUtil.upperCaseFirstLetter(fieldName),
				parameterTypes);
		}

		private static Object _translateValue(
			Class<?> parameterType, Object value) {

			if ((value instanceof Integer) &&
				parameterType.equals(Long.class)) {

				Integer intValue = (Integer)value;

				return intValue.longValue();
			}

			return value;
		}

		private static final Set<Class<?>> _parameterTypes = new HashSet<>(
			Arrays.asList(
				Boolean.class, Date.class, Double.class, Integer.class,
				Long.class, Map.class, String.class));

	}

	protected class GraphQLField {

		public GraphQLField(String key, GraphQLField... graphQLFields) {
			this(key, new HashMap<>(), graphQLFields);
		}

		public GraphQLField(String key, List<GraphQLField> graphQLFields) {
			this(key, new HashMap<>(), graphQLFields);
		}

		public GraphQLField(
			String key, Map<String, Object> parameterMap,
			GraphQLField... graphQLFields) {

			_key = key;
			_parameterMap = parameterMap;
			_graphQLFields = Arrays.asList(graphQLFields);
		}

		public GraphQLField(
			String key, Map<String, Object> parameterMap,
			List<GraphQLField> graphQLFields) {

			_key = key;
			_parameterMap = parameterMap;
			_graphQLFields = graphQLFields;
		}

		@Override
		public String toString() {
			StringBuilder sb = new StringBuilder(_key);

			if (!_parameterMap.isEmpty()) {
				sb.append("(");

				for (Map.Entry<String, Object> entry :
						_parameterMap.entrySet()) {

					sb.append(entry.getKey());
					sb.append(": ");
					sb.append(entry.getValue());
					sb.append(", ");
				}

				sb.setLength(sb.length() - 2);

				sb.append(")");
			}

			if (!_graphQLFields.isEmpty()) {
				sb.append("{");

				for (GraphQLField graphQLField : _graphQLFields) {
					sb.append(graphQLField.toString());
					sb.append(", ");
				}

				sb.setLength(sb.length() - 2);

				sb.append("}");
			}

			return sb.toString();
		}

		private final List<GraphQLField> _graphQLFields;
		private final String _key;
		private final Map<String, Object> _parameterMap;

	}

	private static final com.liferay.portal.kernel.log.Log _log =
		LogFactoryUtil.getLog(
			BaseRepeatableFieldContentSetProviderResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private com.liferay.headless.delivery.resource.v1_0.
		RepeatableFieldContentSetProviderResource
			_repeatableFieldContentSetProviderResource;

}
// LIFERAY-REST-BUILDER-HASH:-1234345411