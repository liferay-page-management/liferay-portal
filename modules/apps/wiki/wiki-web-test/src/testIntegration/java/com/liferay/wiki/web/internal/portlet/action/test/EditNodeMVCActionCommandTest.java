/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.wiki.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactory;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.PortletDisplay;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.wiki.constants.WikiPortletKeys;
import com.liferay.wiki.model.WikiNode;
import com.liferay.wiki.service.WikiNodeLocalService;
import com.liferay.wiki.test.util.WikiTestUtil;

import jakarta.portlet.PortletPreferences;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Georgel Pop
 */
@FeatureFlag("LPD-57283")
@RunWith(Arquillian.class)
public class EditNodeMVCActionCommandTest {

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
	public void testProcessActionWithDesignLibraryMasterLayout()
		throws Exception {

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

		Layout layout = LayoutTestUtil.updateMasterLayoutPageTemplateEntryERC(
			LayoutTestUtil.addTypeContentLayout(_group),
			masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode());

		User user = UserTestUtil.addGroupUser(
			_group, RoleConstants.SITE_MEMBER);

		_testProcessAction(false, layout, masterLayout, user);
		_testProcessAction(true, layout, layout, user);

		_testProcessAction(
			true, layout, masterLayout, TestPropsValues.getUser());
	}

	private void _processAction(
			String cmd, Layout layout, String name, String portletId, User user,
			WikiNode wikiNode)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(Constants.CMD, cmd);
		mockLiferayPortletActionRequest.addParameter("name", name);
		mockLiferayPortletActionRequest.addParameter(
			"nodeId", String.valueOf(wikiNode.getNodeId()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
				_companyLocalService.getCompany(_group.getCompanyId()), _group,
				layout);

			PortletDisplay portletDisplay = themeDisplay.getPortletDisplay();

			portletDisplay.setId(portletId);

			mockLiferayPortletActionRequest.setAttribute(
				WebKeys.THEME_DISPLAY, themeDisplay);

			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest, new MockActionResponse());
		}
	}

	private void _testProcessAction(
			boolean expectedUpdate, Layout layout,
			Layout portletPreferencesLayout, User user)
		throws Exception {

		WikiNode wikiNode1 = WikiTestUtil.addNode(
			user.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
		WikiNode wikiNode2 = WikiTestUtil.addNode(
			user.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		String portletId = PortletIdCodec.encode(
			WikiPortletKeys.WIKI_DISPLAY, PortletIdCodec.generateInstanceId());

		PortletPreferences portletPreferences =
			_portletPreferencesFactory.getLayoutPortletSetup(
				portletPreferencesLayout, portletId, null);

		String[] visibleNodes = {wikiNode1.getName(), wikiNode2.getName()};

		portletPreferences.setValues("visibleNodes", visibleNodes);

		portletPreferences.store();

		String name = RandomTestUtil.randomString();

		_processAction(
			Constants.UPDATE, layout, name, portletId, user, wikiNode1);

		wikiNode1 = _wikiNodeLocalService.getNode(wikiNode1.getNodeId());

		Assert.assertEquals(name, wikiNode1.getName());

		_processAction(
			Constants.DELETE, layout, wikiNode2.getName(), portletId, user,
			wikiNode2);

		Assert.assertNull(
			_wikiNodeLocalService.fetchWikiNode(wikiNode2.getNodeId()));

		portletPreferences =
			_portletPreferencesFactory.getStrictLayoutPortletSetup(
				portletPreferencesLayout, portletId);

		if (expectedUpdate) {
			visibleNodes = new String[] {name};
		}

		Assert.assertArrayEquals(
			visibleNodes, portletPreferences.getValues("visibleNodes", null));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(filter = "mvc.command.name=/wiki/edit_node")
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private PortletPreferencesFactory _portletPreferencesFactory;

	@Inject
	private WikiNodeLocalService _wikiNodeLocalService;

}