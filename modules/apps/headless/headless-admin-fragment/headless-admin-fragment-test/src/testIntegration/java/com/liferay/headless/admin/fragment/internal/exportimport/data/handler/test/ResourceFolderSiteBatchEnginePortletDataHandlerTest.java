/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.fragment.internal.exportimport.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFolderLocalService;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationParameterMapFactoryUtil;
import com.liferay.exportimport.kernel.lar.ExportImportDateUtil;
import com.liferay.exportimport.kernel.lar.ManifestSummary;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.exportimport.kernel.lar.PortletDataContextFactoryUtil;
import com.liferay.exportimport.kernel.lar.PortletDataHandler;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.exportimport.kernel.staging.StagingUtil;
import com.liferay.exportimport.lar.DeletionSystemEventExporter;
import com.liferay.exportimport.test.util.exportimport.data.handler.BaseSiteBatchEnginePortletDataHandlerTestCase;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.headless.admin.fragment.dto.v1_0.ResourceFolder;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Date;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Rubén Pulido
 */
@RunWith(Arquillian.class)
public class ResourceFolderSiteBatchEnginePortletDataHandlerTest
	extends BaseSiteBatchEnginePortletDataHandlerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Override
	@Test
	@TestInfo("LPD-122239")
	public void testExportImportData() throws Exception {
		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		Group group = getGroup();

		FragmentCollection fragmentCollection = _addFragmentCollection(
			group.getGroupId(), true);

		_addFolder(externalReferenceCode, fragmentCollection);

		super.testExportImportData();

		Group targetGroup = getTargetGroup();

		Assert.assertNull(
			_fragmentCollectionLocalService.
				fetchFragmentCollectionByExternalReferenceCode(
					fragmentCollection.getExternalReferenceCode(),
					targetGroup.getGroupId()));
		Assert.assertFalse(
			hasEntry(externalReferenceCode, targetGroup.getGroupId()));
	}

	@Override
	@Test
	@TestInfo("LPD-123107")
	public void testExportImportDeletions() throws Exception {
		super.testExportImportDeletions();

		_testExportImportDeletionsWithDocumentsAndMedia();
	}

	@Override
	@Test
	@TestInfo("LPD-123107")
	public void testPrepareManifestSummary() throws Exception {
		super.testPrepareManifestSummary();

		_testPrepareManifestSummaryWithDeletions();
	}

	@Override
	protected void addEntry(String externalReferenceCode, long groupId)
		throws Exception {

		_addFolder(
			externalReferenceCode, _addFragmentCollection(groupId, false));
	}

	@Override
	protected void deleteEntry(String externalReferenceCode, long groupId)
		throws Exception {

		DLFolder dlFolder = _getDLFolder(externalReferenceCode, groupId);

		_dlAppLocalService.deleteFolder(dlFolder.getFolderId());
	}

	@Override
	protected long getCreatorUserId(String externalReferenceCode, long groupId)
		throws Exception {

		DLFolder dlFolder = _getDLFolder(externalReferenceCode, groupId);

		return dlFolder.getUserId();
	}

	@Override
	protected String getEntityClassName() {
		return ResourceFolder.class.getName();
	}

	@Override
	protected long getPrimaryKey(String externalReferenceCode, long groupId)
		throws Exception {

		DLFolder dlFolder = _getDLFolder(externalReferenceCode, groupId);

		return dlFolder.getFolderId();
	}

	@Override
	protected boolean hasEntry(String externalReferenceCode, long groupId) {
		DLFolder dlFolder =
			_dlFolderLocalService.fetchDLFolderByExternalReferenceCode(
				externalReferenceCode, groupId);

		if (dlFolder == null) {
			return false;
		}

		return true;
	}

	@Override
	protected boolean supportsComments() {
		return false;
	}

	@Override
	protected boolean supportsEmptyEntries() {
		return false;
	}

	@Override
	protected boolean supportsPermissions() {
		return false;
	}

	@Override
	protected void updateCreatorUserId(
			String externalReferenceCode, long groupId, long userId)
		throws Exception {

		DLFolder dlFolder = _getDLFolder(externalReferenceCode, groupId);

		dlFolder.setUserId(userId);

		_dlFolderLocalService.updateDLFolder(dlFolder);
	}

	@Override
	protected void updateEntry(String externalReferenceCode, long groupId)
		throws Exception {

		DLFolder dlFolder = _getDLFolder(externalReferenceCode, groupId);

		_dlAppLocalService.updateFolder(
			dlFolder.getFolderId(), dlFolder.getParentFolderId(),
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(
				groupId, TestPropsValues.getUserId()));
	}

	@Override
	protected void updateModifiedDate(
			String externalReferenceCode, long groupId, Date modifiedDate)
		throws Exception {

		DLFolder dlFolder = _getDLFolder(externalReferenceCode, groupId);

		dlFolder.setModifiedDate(modifiedDate);

		_dlFolderLocalService.updateDLFolder(dlFolder);
	}

	private void _addFolder(
			String externalReferenceCode, FragmentCollection fragmentCollection)
		throws Exception {

		Folder folder = _dlAppLocalService.getFolder(
			fragmentCollection.getResourcesFolderId(true));

		_dlAppLocalService.addFolder(
			externalReferenceCode, TestPropsValues.getUserId(),
			folder.getRepositoryId(), folder.getFolderId(),
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(
				fragmentCollection.getGroupId(), TestPropsValues.getUserId()));
	}

	private FragmentCollection _addFragmentCollection(
			long groupId, boolean marketplace)
		throws Exception {

		return _fragmentCollectionLocalService.addFragmentCollection(
			null, TestPropsValues.getUserId(), groupId,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), marketplace,
			ServiceContextTestUtil.getServiceContext(
				groupId, TestPropsValues.getUserId()));
	}

	private void _assertModelDeletionCounts(Group group, String range)
		throws Exception {

		ManifestSummary dlManifestSummary = _prepareManifestSummary(
			group, _dlPortletDataHandler, range);

		Assert.assertEquals(
			1,
			dlManifestSummary.getModelDeletionCount(
				_dlPortletDataHandler.
					getDeletionSystemEventStagedModelTypes()));

		ManifestSummary fragmentsManifestSummary = _prepareManifestSummary(
			group, portletDataHandler, range);

		Assert.assertEquals(
			1,
			fragmentsManifestSummary.getModelDeletionCount(
				ResourceFolder.class.getName()));
		Assert.assertEquals(
			1,
			fragmentsManifestSummary.getModelDeletionCount(
				portletDataHandler.getDeletionSystemEventStagedModelTypes()));

		Assert.assertEquals(
			1,
			_getDeletionSystemEventsCount(group, _dlPortletDataHandler, range));
		Assert.assertEquals(
			1, _getDeletionSystemEventsCount(group, portletDataHandler, range));
	}

	private DLFolder _getDLFolder(String externalReferenceCode, long groupId)
		throws Exception {

		return _dlFolderLocalService.getDLFolderByExternalReferenceCode(
			externalReferenceCode, groupId);
	}

	private long _getDeletionSystemEventsCount(
			Group group, PortletDataHandler portletDataHandler, String range)
		throws Exception {

		PortletDataContext portletDataContext =
			PortletDataContextFactoryUtil.createPreparePortletDataContext(
				group.getCompanyId(), group.getGroupId(), range, null, null);

		portletDataContext.addDeletionSystemEventStagedModelTypes(
			portletDataHandler.getDeletionSystemEventStagedModelTypes());

		return _deletionSystemEventExporter.getDeletionSystemEventsCount(
			portletDataContext);
	}

	private Map<String, String[]> _getPublishParameterMap(String portletId) {
		return HashMapBuilder.putAll(
			ExportImportConfigurationParameterMapFactoryUtil.
				buildFullPublishParameterMap()
		).put(
			PortletDataHandlerKeys.PORTLET_DATA + StringPool.UNDERLINE +
				portletId,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA_ALL,
			new String[] {Boolean.FALSE.toString()}
		).build();
	}

	private ManifestSummary _prepareManifestSummary(
			Group group, PortletDataHandler portletDataHandler, String range)
		throws Exception {

		PortletDataContext portletDataContext =
			PortletDataContextFactoryUtil.createPreparePortletDataContext(
				group.getCompanyId(), group.getGroupId(), range, null, null);

		portletDataHandler.prepareManifestSummary(portletDataContext);

		return portletDataContext.getManifestSummary();
	}

	private void _testExportImportDeletionsWithDocumentsAndMedia()
		throws Exception {

		Group liveGroup = getGroup();

		GroupTestUtil.enableLocalStaging(liveGroup);

		Group stagingGroup = _groupLocalService.fetchStagingGroup(
			liveGroup.getGroupId());

		String externalReferenceCode1 = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		_dlAppLocalService.addFolder(
			externalReferenceCode1, TestPropsValues.getUserId(),
			stagingGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(
				stagingGroup.getGroupId(), TestPropsValues.getUserId()));

		String externalReferenceCode2 = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		addEntry(externalReferenceCode2, stagingGroup.getGroupId());

		StagingUtil.publishLayouts(
			TestPropsValues.getUserId(), stagingGroup.getGroupId(),
			liveGroup.getGroupId(), false,
			ExportImportConfigurationParameterMapFactoryUtil.
				buildFullPublishParameterMap());

		Assert.assertTrue(
			hasEntry(externalReferenceCode1, liveGroup.getGroupId()));
		Assert.assertTrue(
			hasEntry(externalReferenceCode2, liveGroup.getGroupId()));

		deleteEntry(externalReferenceCode1, stagingGroup.getGroupId());

		StagingUtil.publishLayouts(
			TestPropsValues.getUserId(), stagingGroup.getGroupId(),
			liveGroup.getGroupId(), false,
			_getPublishParameterMap(getPortletId()));

		Assert.assertTrue(
			hasEntry(externalReferenceCode1, liveGroup.getGroupId()));

		deleteEntry(externalReferenceCode2, stagingGroup.getGroupId());

		StagingUtil.publishLayouts(
			TestPropsValues.getUserId(), stagingGroup.getGroupId(),
			liveGroup.getGroupId(), false,
			_getPublishParameterMap(PortletKeys.DOCUMENT_LIBRARY_ADMIN));

		Assert.assertFalse(
			hasEntry(externalReferenceCode1, liveGroup.getGroupId()));
		Assert.assertTrue(
			hasEntry(externalReferenceCode2, liveGroup.getGroupId()));

		StagingUtil.publishLayouts(
			TestPropsValues.getUserId(), stagingGroup.getGroupId(),
			liveGroup.getGroupId(), false,
			_getPublishParameterMap(getPortletId()));

		Assert.assertFalse(
			hasEntry(externalReferenceCode2, liveGroup.getGroupId()));
	}

	private void _testPrepareManifestSummaryWithDeletions() throws Exception {
		Group group = getGroup();

		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		addEntry(externalReferenceCode, group.getGroupId());

		deleteEntry(externalReferenceCode, group.getGroupId());

		Folder folder = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), TestPropsValues.getUserId()));

		_dlAppLocalService.deleteFolder(folder.getFolderId());

		_assertModelDeletionCounts(group, ExportImportDateUtil.RANGE_ALL);
		_assertModelDeletionCounts(
			group, ExportImportDateUtil.RANGE_FROM_LAST_PUBLISH_DATE);
	}

	@Inject
	private DeletionSystemEventExporter _deletionSystemEventExporter;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLFolderLocalService _dlFolderLocalService;

	@Inject(
		filter = "jakarta.portlet.name=" + PortletKeys.DOCUMENT_LIBRARY_ADMIN
	)
	private PortletDataHandler _dlPortletDataHandler;

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

}