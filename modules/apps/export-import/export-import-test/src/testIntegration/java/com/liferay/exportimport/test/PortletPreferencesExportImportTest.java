/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalServiceUtil;
import com.liferay.exportimport.kernel.service.ExportImportLocalServiceUtil;
import com.liferay.exportimport.test.util.lar.BaseExportImportTestCase;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.model.PortletConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil;
import com.liferay.portal.kernel.service.PortletLocalServiceUtil;
import com.liferay.portal.kernel.service.PortletPreferencesLocalServiceUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.kernel.zip.ZipReader;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.PortletPreferences;

import java.io.File;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class PortletPreferencesExportImportTest
	extends BaseExportImportTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		UserTestUtil.setUser(TestPropsValues.getUser());
	}

	@Test
	public void testExportImportGroupEmbeddedPortletPreferences()
		throws Exception {

		String portletInstanceId = PortletIdCodec.encode(
			JournalContentPortletKeys.JOURNAL_CONTENT, "1234");

		Portlet portlet = PortletLocalServiceUtil.getPortletById(
			JournalContentPortletKeys.JOURNAL_CONTENT);

		_addGroupEmbeddedPortlet(
			portletInstanceId, portlet,
			_getPortletPreferencesXML("name", new String[] {"value"}));

		exportImportLayouts(
			new long[] {layout.getLayoutId()}, getImportParameterMap());

		PortletPreferences portletPreferences =
			PortletPreferencesFactoryUtil.getLayoutPortletSetup(
				importedGroup.getCompanyId(), importedGroup.getGroupId(),
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT,
				PortletKeys.PREFS_PLID_SHARED, portletInstanceId,
				PortletConstants.DEFAULT_PREFERENCES);

		Assert.assertEquals(
			"value", portletPreferences.getValue("name", StringPool.BLANK));
	}

	@FeatureFlag("LPD-57283")
	@Test
	@TestInfo("LPD-123000")
	public void testExportImportPortletInfoWithDesignLibraryMasterLayout()
		throws Exception {

		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			group.getCompanyId(), true, "LPD-57283");

		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			group.getGroupId(), true);

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		String portletId = PortletIdCodec.encode(
			JournalContentPortletKeys.JOURNAL_CONTENT);

		Portlet portlet = PortletLocalServiceUtil.getPortletById(
			JournalContentPortletKeys.JOURNAL_CONTENT);

		String value = RandomTestUtil.randomString();

		PortletPreferencesLocalServiceUtil.addPortletPreferences(
			group.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
			PortletKeys.PREFS_OWNER_TYPE_LAYOUT,
			masterLayoutPageTemplateEntry.getPlid(), portletId, portlet,
			StringBundler.concat(
				"<portlet-preferences><preference><name>lfrScopeType</name>",
				"<value>company</value></preference><preference><name>name",
				"</name><value>", value,
				"</value></preference></portlet-preferences>"));

		_addGroupEmbeddedPortlet(
			portletId, portlet,
			_getPortletPreferencesXML(
				"name", new String[] {RandomTestUtil.randomString()}));

		layout = LayoutLocalServiceUtil.updateMasterLayoutPageTemplateEntry(
			group.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode());

		User user = TestPropsValues.getUser();

		larFile = ExportImportLocalServiceUtil.exportPortletInfoAsFile(
			ExportImportConfigurationLocalServiceUtil.
				addDraftExportImportConfiguration(
					user.getUserId(),
					ExportImportConfigurationConstants.TYPE_EXPORT_PORTLET,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildExportPortletSettingsMap(
							user, layout.getPlid(), group.getGroupId(),
							portletId, getExportParameterMap(),
							RandomTestUtil.randomString())));

		_assertScopeType("company", larFile);

		importedLayout = LayoutTestUtil.addTypePortletLayout(importedGroup);

		ExportImportLocalServiceUtil.importPortletInfo(
			ExportImportConfigurationLocalServiceUtil.
				addDraftExportImportConfiguration(
					user.getUserId(),
					ExportImportConfigurationConstants.TYPE_IMPORT_PORTLET,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildImportPortletSettingsMap(
							user, importedLayout.getPlid(),
							importedGroup.getGroupId(), portletId,
							getImportParameterMap())),
			larFile);

		_assertPortletPreferenceValue(
			value, importedGroup.getGroupId(), PortletKeys.PREFS_PLID_SHARED,
			portletId);
		_assertPortletPreferenceValue(
			value, PortletKeys.PREFS_OWNER_ID_DEFAULT, importedLayout.getPlid(),
			portletId);
	}

	private void _addGroupEmbeddedPortlet(
		String portletInstanceId, Portlet portlet, String portletPreferences) {

		PortletPreferencesLocalServiceUtil.addPortletPreferences(
			group.getCompanyId(), group.getGroupId(),
			PortletKeys.PREFS_OWNER_TYPE_LAYOUT, PortletKeys.PREFS_PLID_SHARED,
			portletInstanceId, portlet, portletPreferences);

		PortletPreferencesLocalServiceUtil.addPortletPreferences(
			group.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
			PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
			portletInstanceId, portlet, PortletConstants.DEFAULT_PREFERENCES);
	}

	private void _assertPortletPreferenceValue(
		String expectedValue, long ownerId, long plid, String portletId) {

		PortletPreferences portletPreferences =
			PortletPreferencesLocalServiceUtil.getStrictPreferences(
				importedGroup.getCompanyId(), ownerId,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, plid, portletId);

		Assert.assertEquals(
			expectedValue, portletPreferences.getValue("name", null));
	}

	private void _assertScopeType(String expectedScopeType, File file)
		throws Exception {

		try (ZipReader zipReader = new ZipReader(file)) {
			List<String> entries = ListUtil.filter(
				zipReader.getEntries(),
				entry -> entry.endsWith("/portlet.xml"));

			Document document = SAXReaderUtil.read(
				zipReader.getEntryAsString(entries.get(0)));

			Element rootElement = document.getRootElement();

			Assert.assertEquals(
				expectedScopeType,
				rootElement.attributeValue("scope-layout-type"));
		}
	}

	private String _getPortletPreferencesXML(String name, String[] values) {
		StringBundler sb = new StringBundler();

		sb.append("<portlet-preferences>");

		if ((name != null) || (values != null)) {
			sb.append("<preference>");

			if (name != null) {
				sb.append("<name>");
				sb.append(name);
				sb.append("</name>");
			}

			if (values != null) {
				for (String value : values) {
					sb.append("<value>");
					sb.append(value);
					sb.append("</value>");
				}
			}

			sb.append("</preference>");
		}

		sb.append("</portlet-preferences>");

		return sb.toString();
	}

}