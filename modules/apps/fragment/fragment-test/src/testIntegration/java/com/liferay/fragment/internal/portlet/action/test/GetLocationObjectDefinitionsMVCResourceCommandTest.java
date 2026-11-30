/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.definition.setting.builder.ObjectDefinitionSettingBuilder;
import com.liferay.object.field.builder.LocationObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectDefinitionSetting;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.ByteArrayOutputStream;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Sandro Chinea
 */
@RunWith(Arquillian.class)
public class GetLocationObjectDefinitionsMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testServeResource() throws Exception {
		Group group = GroupTestUtil.addGroup();

		String locationObjectFieldName = "a" + RandomTestUtil.randomString();
		String titleObjectFieldName = "a" + RandomTestUtil.randomString();

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Arrays.asList(
					_getLocationObjectField(locationObjectFieldName),
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						titleObjectFieldName
					).build()));

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectDefinition.getObjectDefinitionId(), titleObjectFieldName);

		objectDefinition =
			_objectDefinitionLocalService.updateTitleObjectFieldId(
				objectDefinition.getObjectDefinitionId(),
				objectField.getObjectFieldId());

		_testServeResource(
			group, locationObjectFieldName, objectDefinition,
			titleObjectFieldName);
		_testServeResourceWithDisplayPageTemplate(group, objectDefinition);

		_testServeResourceWithDisplayPageTemplateWithoutLocation(group);

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		GroupTestUtil.deleteGroup(group);
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			null, DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());
	}

	private ObjectDefinition _addDepotObjectDefinition(
			ObjectDefinitionSetting... objectDefinitionSettings)
		throws Exception {

		ObjectFolder objectFolder =
			_objectFolderLocalService.getOrAddEmptyObjectFolder(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId());

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(),
				objectFolder.getObjectFolderId(), null, null, true, false, true,
				false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_DEPOT,
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				Arrays.asList(objectDefinitionSettings),
				Collections.singletonList(
					_getLocationObjectField(
						"a" + RandomTestUtil.randomString())),
				Collections.emptyList(), new ServiceContext());

		return _objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());
	}

	private ObjectField _getLocationObjectField(String name) {
		return new LocationObjectFieldBuilder(
		).labelMap(
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
		).name(
			name
		).build();
	}

	private ObjectDefinitionSetting _getObjectDefinitionSetting(
		String name, String value) {

		return new ObjectDefinitionSettingBuilder(
		).name(
			name
		).value(
			value
		).build();
	}

	private JSONObject _serveResource(Group group, Layout layout)
		throws Exception {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(group.getCompanyId()));
		themeDisplay.setLayout(layout);
		themeDisplay.setLocale(LocaleUtil.getSiteDefault());
		themeDisplay.setScopeGroupId(group.getGroupId());

		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		MockLiferayResourceResponse mockLiferayResourceResponse =
			new MockLiferayResourceResponse();

		_mvcResourceCommand.serveResource(
			mockLiferayResourceRequest, mockLiferayResourceResponse);

		ByteArrayOutputStream byteArrayOutputStream =
			(ByteArrayOutputStream)
				mockLiferayResourceResponse.getPortletOutputStream();

		return _jsonFactory.createJSONObject(byteArrayOutputStream.toString());
	}

	private void _testServeResource(
			Group group, String locationObjectFieldName,
			ObjectDefinition objectDefinition, String titleObjectFieldName)
		throws Exception {

		ObjectDefinition textObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		DepotEntry connectedDepotEntry = _addDepotEntry();

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			connectedDepotEntry.getDepotEntryId(), group.getGroupId());

		DepotEntry depotEntry = _addDepotEntry();

		ObjectDefinition acceptAllGroupsDepotObjectDefinition =
			_addDepotObjectDefinition(
				_getObjectDefinitionSetting(
					ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
					Boolean.TRUE.toString()));
		ObjectDefinition connectedDepotObjectDefinition =
			_addDepotObjectDefinition(
				_getObjectDefinitionSetting(
					ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
					String.valueOf(connectedDepotEntry.getGroupId())));
		ObjectDefinition defaultDepotObjectDefinition =
			_addDepotObjectDefinition();
		ObjectDefinition depotObjectDefinition = _addDepotObjectDefinition(
			_getObjectDefinitionSetting(
				ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
				String.valueOf(depotEntry.getGroupId())));

		JSONObject jsonObject = _serveResource(
			group, LayoutTestUtil.addTypeContentLayout(group));

		Assert.assertNull(
			jsonObject.getJSONObject("displayPageObjectDefinition"));

		Map<String, JSONObject> objectDefinitionJSONObjects =
			JSONUtil.toJSONObjectMap(
				jsonObject.getJSONArray("objectDefinitions"), "className");

		JSONObject objectDefinitionJSONObject = objectDefinitionJSONObjects.get(
			objectDefinition.getClassName());

		Assert.assertEquals(
			_portal.getClassNameId(objectDefinition.getClassName()),
			objectDefinitionJSONObject.getLong("classNameId"));
		Assert.assertEquals(
			"/o" + objectDefinition.getRESTContextPath(),
			objectDefinitionJSONObject.getString("restContextPath"));
		Assert.assertEquals(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			objectDefinitionJSONObject.getString(
				"titleObjectFieldBusinessType"));
		Assert.assertEquals(
			titleObjectFieldName,
			objectDefinitionJSONObject.getString("titleObjectFieldName"));

		JSONArray objectFieldsJSONArray =
			objectDefinitionJSONObject.getJSONArray("objectFields");

		JSONObject objectFieldJSONObject = objectFieldsJSONArray.getJSONObject(
			0);

		Assert.assertEquals(
			locationObjectFieldName, objectFieldJSONObject.getString("name"));

		Assert.assertEquals(1, objectFieldsJSONArray.length());

		Assert.assertTrue(
			objectDefinitionJSONObjects.containsKey(
				acceptAllGroupsDepotObjectDefinition.getClassName()));
		Assert.assertTrue(
			objectDefinitionJSONObjects.containsKey(
				connectedDepotObjectDefinition.getClassName()));
		Assert.assertTrue(
			objectDefinitionJSONObjects.containsKey(
				defaultDepotObjectDefinition.getClassName()));
		Assert.assertFalse(
			objectDefinitionJSONObjects.containsKey(
				depotObjectDefinition.getClassName()));
		Assert.assertFalse(
			objectDefinitionJSONObjects.containsKey(
				textObjectDefinition.getClassName()));

		_objectDefinitionLocalService.deleteObjectDefinition(
			acceptAllGroupsDepotObjectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(
			connectedDepotObjectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(
			defaultDepotObjectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(
			depotObjectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(
			textObjectDefinition);

		_depotEntryLocalService.deleteDepotEntry(connectedDepotEntry);
		_depotEntryLocalService.deleteDepotEntry(depotEntry);
	}

	private void _testServeResourceWithDisplayPageTemplate(
			Group group, ObjectDefinition objectDefinition)
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				group.getGroupId(),
				_portal.getClassNameId(objectDefinition.getClassName()), null);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		JSONObject jsonObject = _serveResource(
			group, layout.fetchDraftLayout());

		JSONObject displayPageObjectDefinitionJSONObject =
			jsonObject.getJSONObject("displayPageObjectDefinition");

		Assert.assertEquals(
			objectDefinition.getClassName(),
			displayPageObjectDefinitionJSONObject.getString("className"));
	}

	private void _testServeResourceWithDisplayPageTemplateWithoutLocation(
			Group group)
		throws Exception {

		ObjectDefinition textObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				group.getGroupId(),
				_portal.getClassNameId(textObjectDefinition.getClassName()),
				null);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		JSONObject jsonObject = _serveResource(
			group, layout.fetchDraftLayout());

		Assert.assertNull(
			jsonObject.getJSONObject("displayPageObjectDefinition"));

		_objectDefinitionLocalService.deleteObjectDefinition(
			textObjectDefinition);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(
		filter = "mvc.command.name=/location_map_fragment/get_location_object_definitions"
	)
	private MVCResourceCommand _mvcResourceCommand;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectFieldLocalService _objectFieldLocalService;

	@Inject
	private ObjectFolderLocalService _objectFolderLocalService;

	@Inject
	private Portal _portal;

}