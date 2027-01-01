/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.service.permission.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.constants.LayoutPortletKeys;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactory;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.permission.PortletPermissionUtil;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;
import jakarta.portlet.Portlet;
import jakarta.portlet.PortletPreferences;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Georgel Pop
 */
@FeatureFlag("LPD-57283")
@RunWith(Arquillian.class)
public class PortletPermissionUtilTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	@TestInfo("LPD-123000")
	public void testContainsWithDesignLibraryMasterLayout() throws Exception {
		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			_group.getCompanyId(), true, "LPD-57283");

		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			_group.getGroupId(), true);

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		Layout masterLayout = _layoutLocalService.getLayout(
			masterLayoutPageTemplateEntry.getPlid());

		String masterLayoutPortletId = _addPortletPreferences(masterLayout);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		draftLayout = _layoutLocalService.updateMasterLayoutPageTemplateEntry(
			draftLayout.getGroupId(), draftLayout.isPrivateLayout(),
			draftLayout.getLayoutId(),
			masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode());

		layout = _layoutLocalService.copyLayoutContent(draftLayout, layout);

		String layoutPortletId = _addPortletPreferences(draftLayout, layout);

		User user = UserTestUtil.addGroupAdminUser(_group);
		String value = RandomTestUtil.randomString();

		_assertContains(true, layout, layoutPortletId, user);

		_updateLookAndFeel(layout, layoutPortletId, user, value);
		_updatePortletTitle(layout, layoutPortletId, user, value);

		_assertPortletPreferences(value, layout, layoutPortletId);

		_assertContains(false, layout, masterLayoutPortletId, user);

		_updateLookAndFeel(layout, masterLayoutPortletId, user, value);
		_updatePortletTitle(layout, masterLayoutPortletId, user, value);

		_assertPortletPreferences(null, masterLayout, masterLayoutPortletId);

		com.liferay.portal.kernel.model.Portlet portlet =
			_portletLocalService.getPortletById(
				_group.getCompanyId(), masterLayoutPortletId);

		portlet = portlet.getClonedInstance(masterLayoutPortletId);

		portlet.setPreferencesOwnedByGroup(false);

		_assertContains(false, true, layout, portlet, user);

		portlet.setPreferencesOwnedByGroup(true);
		portlet.setPreferencesUniquePerLayout(false);

		_assertContains(false, true, layout, portlet, user);

		try {
			_editConfiguration(layout, masterLayoutPortletId, user);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertNotNull(principalException);
		}

		_assertContains(
			true, layout, masterLayoutPortletId, TestPropsValues.getUser());

		_updateLookAndFeel(
			layout, masterLayoutPortletId, TestPropsValues.getUser(), value);
		_updatePortletTitle(
			layout, masterLayoutPortletId, TestPropsValues.getUser(), value);

		_assertPortletPreferences(value, masterLayout, masterLayoutPortletId);
	}

	private String _addPortletPreferences(Layout... layouts) {
		String portletId = PortletIdCodec.encode(
			LayoutPortletKeys.LAYOUT_TEST_PORTLET,
			PortletIdCodec.generateInstanceId());

		for (Layout layout : layouts) {
			_portletPreferencesFactory.getLayoutPortletSetup(
				layout, portletId, null);
		}

		return portletId;
	}

	private void _assertContains(
			boolean expectedConfiguration, boolean expectedPreferences,
			Layout layout, com.liferay.portal.kernel.model.Portlet portlet,
			User user)
		throws Exception {

		PermissionChecker permissionChecker =
			PermissionCheckerFactoryUtil.create(user);

		Assert.assertEquals(
			expectedConfiguration,
			PortletPermissionUtil.contains(
				permissionChecker, layout, portlet, ActionKeys.CONFIGURATION));
		Assert.assertEquals(
			expectedPreferences,
			PortletPermissionUtil.contains(
				permissionChecker, layout, portlet,
				ActionKeys.GUEST_PREFERENCES));
		Assert.assertEquals(
			expectedPreferences,
			PortletPermissionUtil.contains(
				permissionChecker, layout, portlet, ActionKeys.PREFERENCES));
	}

	private void _assertContains(
			boolean expected, Layout layout, String portletId, User user)
		throws Exception {

		PermissionChecker permissionChecker =
			PermissionCheckerFactoryUtil.create(user);

		Assert.assertEquals(
			expected,
			PortletPermissionUtil.contains(
				permissionChecker, layout, portletId,
				ActionKeys.CONFIGURATION));
		Assert.assertEquals(
			expected,
			PortletPermissionUtil.contains(
				permissionChecker, layout, portletId,
				ActionKeys.GUEST_PREFERENCES));
		Assert.assertEquals(
			expected,
			PortletPermissionUtil.contains(
				permissionChecker, layout, portletId, ActionKeys.PREFERENCES));
	}

	private void _assertPortletPreferences(
			String expectedValue, Layout layout, String portletId)
		throws Exception {

		PortletPreferences portletPreferences =
			_portletPreferencesFactory.getStrictLayoutPortletSetup(
				layout, portletId);

		Assert.assertEquals(
			expectedValue,
			portletPreferences.getValue(
				"portletSetupPortletDecoratorId", null));

		ThemeDisplay themeDisplay = _getThemeDisplay(
			layout, TestPropsValues.getUser());

		Assert.assertEquals(
			expectedValue,
			portletPreferences.getValue(
				"portletSetupTitle_" + themeDisplay.getLanguageId(), null));
	}

	private void _editConfiguration(Layout layout, String portletId, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout, user));
		mockLiferayPortletActionRequest.setParameter(
			"portletResource", portletId);

		ReflectionTestUtil.invoke(
			_portletConfigurationPortlet, "editConfiguration",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest, new MockActionResponse());
	}

	private ThemeDisplay _getThemeDisplay(Layout layout, User user)
		throws Exception {

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(_group.getCompanyId()), _group,
			layout);

		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setUser(user);

		return themeDisplay;
	}

	private void _updateLookAndFeel(
			Layout layout, String portletId, User user, String value)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout, user));
		mockLiferayPortletActionRequest.setParameter(
			"portletDecoratorId", value);
		mockLiferayPortletActionRequest.setParameter("portletId", portletId);

		ReflectionTestUtil.invoke(
			_portletConfigurationCSSPortlet, "updateLookAndFeel",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest, new MockActionResponse());
	}

	private void _updatePortletTitle(
			Layout layout, String portletId, User user, String value)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout, user));
		mockHttpServletRequest.setParameter("portletId", portletId);
		mockHttpServletRequest.setParameter("title", value);

		_updatePortletTitleStrutsAction.execute(
			mockHttpServletRequest, new MockHttpServletResponse());
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(
		filter = "jakarta.portlet.name=com_liferay_portlet_configuration_css_web_portlet_PortletConfigurationCSSPortlet"
	)
	private Portlet _portletConfigurationCSSPortlet;

	@Inject(
		filter = "jakarta.portlet.name=com_liferay_portlet_configuration_web_portlet_PortletConfigurationPortlet"
	)
	private Portlet _portletConfigurationPortlet;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private PortletPreferencesFactory _portletPreferencesFactory;

	@Inject(filter = "path=/portal/update_portlet_title")
	private StrutsAction _updatePortletTitleStrutsAction;

}