/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.publisher.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.ConfigurationAction;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletPreferences;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Georgel Pop
 */
@RunWith(Arquillian.class)
public class AssetPublisherConfigurationActionTest {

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

	@FeatureFlag("LPD-57283")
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

		String portletId = LayoutTestUtil.addPortletToLayout(
			masterLayout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			Collections.singletonMap(
				"selectionStyle", new String[] {"asset-list"}));

		Layout layout = LayoutTestUtil.updateMasterLayoutPageTemplateEntryERC(
			LayoutTestUtil.addTypePortletLayout(_group),
			masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode());

		String layoutPortletId = LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			Collections.singletonMap(
				"selectionStyle", new String[] {"asset-list"}));

		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addAssetListEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(), 0,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_processAction(
			String.valueOf(assetListEntry.getAssetListEntryId()),
			layout.getPlid(), layoutPortletId);
		_processAction(
			String.valueOf(assetListEntry.getAssetListEntryId()),
			layout.getPlid(), portletId);

		PortletPreferences portletPreferences =
			PortletPreferencesFactoryUtil.getExistingPortletSetup(
				masterLayout, portletId);

		Assert.assertEquals(
			assetListEntry.getExternalReferenceCode(),
			portletPreferences.getValue(
				"assetListEntryExternalReferenceCode", null));
		Assert.assertEquals(
			_group.getExternalReferenceCode(),
			portletPreferences.getValue(
				"assetListEntryGroupExternalReferenceCode", null));

		portletPreferences =
			PortletPreferencesFactoryUtil.getExistingPortletSetup(
				layout, layoutPortletId);

		Assert.assertEquals(
			assetListEntry.getExternalReferenceCode(),
			portletPreferences.getValue(
				"assetListEntryExternalReferenceCode", null));
		Assert.assertNull(
			portletPreferences.getValue(
				"assetListEntryGroupExternalReferenceCode", null));
	}

	private void _processAction(
			String assetListEntryId, long plid, String portletId)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			Constants.CMD, Constants.UPDATE);
		mockLiferayPortletActionRequest.addParameter(
			"portletResource", portletId);
		mockLiferayPortletActionRequest.addParameter(
			"preferences--assetListEntryId--", assetListEntryId);
		mockLiferayPortletActionRequest.addParameter(
			"preferences--emailAssetEntryAddedEnabled--", "false");
		mockLiferayPortletActionRequest.addParameter(
			"preferences--selectionStyle--", "asset-list");

		Layout layout = _layoutLocalService.getLayout(plid);

		mockLiferayPortletActionRequest.setAttribute(WebKeys.LAYOUT, layout);

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));
		themeDisplay.setLayout(layout);
		themeDisplay.setLayoutSet(layout.getLayoutSet());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletActionRequest.setPreferences(
			PortletPreferencesFactoryUtil.getStrictLayoutPortletSetup(
				layout, portletId));

		_configurationAction.processAction(
			null, mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());
	}

	@Inject
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(
		filter = "jakarta.portlet.name=" + AssetPublisherPortletKeys.ASSET_PUBLISHER
	)
	private ConfigurationAction _configurationAction;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

}