/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.content.web.internal.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletLayoutListener;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactory;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletPreferences;

import java.util.List;
import java.util.Objects;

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
public class JournalContentPortletLayoutListenerTest {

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
	public void testOnSetupWithDesignLibraryMasterLayout() throws Exception {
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

		JournalArticle journalArticle1 = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);
		JournalArticle journalArticle2 = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		String portletId = _getPortletId();

		_updatePortletPreferences(
			journalArticle1,
			_portletPreferencesFactory.getLayoutPortletSetup(
				layout, portletId, null));

		_testOnSetup(journalArticle1, layout, portletId);

		portletId = _getPortletId();

		_updatePortletPreferences(
			journalArticle1,
			_portletPreferencesFactory.getLayoutPortletSetup(
				layout, portletId, null));
		_updatePortletPreferences(
			journalArticle1,
			_portletPreferencesFactory.getLayoutPortletSetup(
				layout.getCompanyId(), layout.getGroupId(),
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT,
				PortletKeys.PREFS_PLID_SHARED, portletId, null));
		_updatePortletPreferences(
			journalArticle2,
			_portletPreferencesFactory.getLayoutPortletSetup(
				masterLayout, portletId, null));

		_testOnSetup(journalArticle2, layout, portletId);
	}

	private String _getPortletId() {
		return PortletIdCodec.encode(
			JournalContentPortletKeys.JOURNAL_CONTENT,
			PortletIdCodec.generateInstanceId());
	}

	private void _testOnSetup(
			JournalArticle expectedJournalArticle, Layout layout,
			String portletId)
		throws Exception {

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		try {
			_portletLayoutListener.onSetup(portletId, layout.getPlid());
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		List<LayoutClassedModelUsage> layoutClassedModelUsages =
			ListUtil.filter(
				_layoutClassedModelUsageLocalService.
					getLayoutClassedModelUsagesByPlid(layout.getPlid()),
				layoutClassedModelUsage -> Objects.equals(
					portletId, layoutClassedModelUsage.getContainerKey()));

		LayoutClassedModelUsage layoutClassedModelUsage =
			layoutClassedModelUsages.get(0);

		Assert.assertEquals(
			expectedJournalArticle.getResourcePrimKey(),
			layoutClassedModelUsage.getClassPK());

		Assert.assertEquals(
			layoutClassedModelUsages.toString(), 1,
			layoutClassedModelUsages.size());
	}

	private void _updatePortletPreferences(
			JournalArticle journalArticle,
			PortletPreferences portletPreferences)
		throws Exception {

		portletPreferences.setValue(
			"articleExternalReferenceCode",
			journalArticle.getExternalReferenceCode());

		portletPreferences.store();
	}

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(
		filter = "jakarta.portlet.name=" + JournalContentPortletKeys.JOURNAL_CONTENT
	)
	private PortletLayoutListener _portletLayoutListener;

	@Inject
	private PortletPreferencesFactory _portletPreferencesFactory;

}