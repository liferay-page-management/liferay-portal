/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.renderer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.constants.FragmentEntryLinkConstants;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.renderer.DefaultFragmentRendererContext;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.field.builder.LocationObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.servlet.taglib.aui.ScriptData;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.struts.Definition;
import com.liferay.portal.struts.TilesUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;
import java.io.StringWriter;

import java.util.Arrays;
import java.util.HashMap;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Sandro Chinea
 */
@FeatureFlag("LPD-70668")
@RunWith(Arquillian.class)
public class LocationMapFragmentRendererTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testRender() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(TestPropsValues.getGroupId()));

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId());

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		try {
			ObjectDefinition objectDefinition =
				ObjectDefinitionTestUtil.publishObjectDefinition(
					Arrays.asList(
						new LocationObjectFieldBuilder(
						).labelMap(
							RandomTestUtil.randomLocaleStringMap()
						).name(
							"location"
						).build(),
						new LocationObjectFieldBuilder(
						).labelMap(
							RandomTestUtil.randomLocaleStringMap()
						).name(
							"otherLocation"
						).build()));

			String address = RandomTestUtil.randomString();
			double latitude = RandomTestUtil.randomDouble();
			double longitude = RandomTestUtil.randomDouble();
			String otherAddress = RandomTestUtil.randomString();

			ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
				0, TestPropsValues.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null,
				HashMapBuilder.<String, Serializable>put(
					"able", RandomTestUtil.randomString()
				).put(
					"location",
					HashMapBuilder.<String, Serializable>put(
						"address", address
					).put(
						"latitude", latitude
					).put(
						"longitude", longitude
					).build()
				).put(
					"otherLocation",
					HashMapBuilder.<String, Serializable>put(
						"address", otherAddress
					).build()
				).build(),
				serviceContext);

			_testRenderInEditMode(
				address, latitude, layout, longitude, objectEntry);
			_testRenderInViewMode(layout, objectEntry);
			_testRenderWithFieldName(layout, objectEntry, otherAddress);
			_testRenderWithoutPermission(layout, objectEntry);

			_testRenderWithoutItem(layout);
			_testRenderWithoutLocation(layout, objectDefinition);

			_objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private FragmentEntryLink _addFragmentEntryLink(
			String editableValues, Layout layout)
		throws Exception {

		return _fragmentEntryLinkLocalService.addFragmentEntryLink(
			null, TestPropsValues.getUserId(), layout.getGroupId(), null, null,
			null,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()),
			layout.getPlid(), StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, editableValues,
			StringPool.BLANK, 0, RandomTestUtil.randomString(),
			FragmentConstants.TYPE_COMPONENT,
			ServiceContextThreadLocal.getServiceContext());
	}

	private String _getEditableValues(
		boolean displayPopoverOnHover, String fieldName,
		boolean keepPopoverOpenInEditMode, ObjectEntry objectEntry) {

		return JSONUtil.put(
			FragmentEntryProcessorConstants.
				KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
			JSONUtil.put(
				"displayPopoverOnHover", displayPopoverOnHover
			).put(
				"fieldName", fieldName
			).put(
				"item",
				JSONUtil.put(
					"className", objectEntry.getModelClassName()
				).put(
					"classNameId",
					String.valueOf(
						_portal.getClassNameId(objectEntry.getModelClassName()))
				).put(
					"classPK", String.valueOf(objectEntry.getObjectEntryId())
				)
			).put(
				"keepPopoverOpenInEditMode", keepPopoverOpenInEditMode
			)
		).toString();
	}

	private String _render(
			FragmentEntryLink fragmentEntryLink, Layout layout, String mode)
		throws Exception {

		DefaultFragmentRendererContext defaultFragmentRendererContext =
			new DefaultFragmentRendererContext(fragmentEntryLink);

		defaultFragmentRendererContext.setMode(mode);

		HttpServletRequest httpServletRequest = new MockHttpServletRequest();

		httpServletRequest.setAttribute(
			TilesUtil.DEFINITION,
			new Definition(StringPool.BLANK, new HashMap<>()));

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(layout.getCompanyId()),
			layout.getGroup(), layout);

		themeDisplay.setRequest(httpServletRequest);

		httpServletRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		serviceContext.setRequest(httpServletRequest);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_fragmentRenderer.render(
			defaultFragmentRendererContext, httpServletRequest,
			mockHttpServletResponse);

		ScriptData scriptData = (ScriptData)httpServletRequest.getAttribute(
			WebKeys.AUI_SCRIPT_DATA);

		if (scriptData == null) {
			return mockHttpServletResponse.getContentAsString();
		}

		StringWriter stringWriter = new StringWriter();

		scriptData.writeTo(stringWriter);

		return String.valueOf(stringWriter.getBuffer());
	}

	private void _testRenderInEditMode(
			String address, double latitude, Layout layout, double longitude,
			ObjectEntry objectEntry)
		throws Exception {

		String content = _render(
			_addFragmentEntryLink(
				_getEditableValues(
					RandomTestUtil.randomBoolean(), StringPool.BLANK, true,
					objectEntry),
				layout),
			layout, FragmentEntryLinkConstants.EDIT);

		Assert.assertTrue(content.contains("\"address\":\"" + address + "\""));
		Assert.assertTrue(content.contains("\"editMode\":true"));
		Assert.assertTrue(content.contains("\"latitude\":" + latitude));
		Assert.assertTrue(content.contains("\"longitude\":" + longitude));
		Assert.assertTrue(
			content.contains("\"mapProviderKey\":\"OpenStreetMap\""));
		Assert.assertTrue(content.contains("\"popover\":\"always\""));

		String titleValue = objectEntry.getTitleValue(
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()));

		Assert.assertTrue(content.contains("\"title\":\"" + titleValue + "\""));

		content = _render(
			_addFragmentEntryLink(
				_getEditableValues(true, StringPool.BLANK, false, objectEntry),
				layout),
			layout, FragmentEntryLinkConstants.EDIT);

		Assert.assertTrue(content.contains("\"popover\":\"click\""));
	}

	private void _testRenderInViewMode(Layout layout, ObjectEntry objectEntry)
		throws Exception {

		String content = _render(
			_addFragmentEntryLink(
				_getEditableValues(
					false, StringPool.BLANK, RandomTestUtil.randomBoolean(),
					objectEntry),
				layout),
			layout, FragmentEntryLinkConstants.VIEW);

		Assert.assertTrue(content.contains("\"editMode\":false"));
		Assert.assertTrue(content.contains("\"popover\":\"click\""));

		content = _render(
			_addFragmentEntryLink(
				_getEditableValues(
					true, StringPool.BLANK, RandomTestUtil.randomBoolean(),
					objectEntry),
				layout),
			layout, FragmentEntryLinkConstants.VIEW);

		Assert.assertTrue(content.contains("\"popover\":\"hover\""));
	}

	private void _testRenderWithFieldName(
			Layout layout, ObjectEntry objectEntry, String otherAddress)
		throws Exception {

		String content = _render(
			_addFragmentEntryLink(
				_getEditableValues(
					RandomTestUtil.randomBoolean(), "otherLocation",
					RandomTestUtil.randomBoolean(), objectEntry),
				layout),
			layout, FragmentEntryLinkConstants.VIEW);

		Assert.assertTrue(
			content.contains("\"address\":\"" + otherAddress + "\""));
	}

	private void _testRenderWithoutItem(Layout layout) throws Exception {
		String editableValues = JSONUtil.put(
			FragmentEntryProcessorConstants.
				KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
			JSONUtil.put("fieldName", StringPool.BLANK)
		).toString();

		String content = _render(
			_addFragmentEntryLink(editableValues, layout), layout,
			FragmentEntryLinkConstants.EDIT);

		Assert.assertTrue(
			content.contains(
				LanguageUtil.get(LocaleUtil.getSiteDefault(), "select-entry")));

		content = _render(
			_addFragmentEntryLink(editableValues, layout), layout,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(StringPool.BLANK, content);
	}

	private void _testRenderWithoutLocation(
			Layout layout, ObjectDefinition objectDefinition)
		throws Exception {

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"able", RandomTestUtil.randomString()
			).build(),
			ServiceContextThreadLocal.getServiceContext());

		String content = _render(
			_addFragmentEntryLink(
				_getEditableValues(
					RandomTestUtil.randomBoolean(), StringPool.BLANK,
					RandomTestUtil.randomBoolean(), objectEntry),
				layout),
			layout, FragmentEntryLinkConstants.EDIT);

		Assert.assertTrue(
			content.contains(
				LanguageUtil.get(
					LocaleUtil.getSiteDefault(),
					"the-selected-field-does-not-have-a-valid-location.-add-" +
						"a-valid-location-or-choose-a-different-field-to-" +
							"display-the-map")));
	}

	private void _testRenderWithoutPermission(
			Layout layout, ObjectEntry objectEntry)
		throws Exception {

		Role role = _roleLocalService.getRole(
			objectEntry.getCompanyId(), RoleConstants.GUEST);

		_resourcePermissionLocalService.removeResourcePermission(
			objectEntry.getCompanyId(), objectEntry.getModelClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getObjectEntryId()), role.getRoleId(),
			ActionKeys.VIEW);

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(UserTestUtil.addUser()));

			String content = _render(
				_addFragmentEntryLink(
					_getEditableValues(
						RandomTestUtil.randomBoolean(), StringPool.BLANK,
						RandomTestUtil.randomBoolean(), objectEntry),
					layout),
				layout, FragmentEntryLinkConstants.EDIT);

			Assert.assertTrue(
				content.contains(
					LanguageUtil.get(
						LocaleUtil.getSiteDefault(),
						"this-content-cannot-be-displayed-due-to-permission-" +
							"restrictions")));

			content = _render(
				_addFragmentEntryLink(
					_getEditableValues(
						RandomTestUtil.randomBoolean(), StringPool.BLANK,
						RandomTestUtil.randomBoolean(), objectEntry),
					layout),
				layout, FragmentEntryLinkConstants.VIEW);

			Assert.assertEquals(StringPool.BLANK, content);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(permissionChecker);
		}
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject(
		filter = "component.name=com.liferay.fragment.internal.renderer.LocationMapFragmentRenderer"
	)
	private FragmentRenderer _fragmentRenderer;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}