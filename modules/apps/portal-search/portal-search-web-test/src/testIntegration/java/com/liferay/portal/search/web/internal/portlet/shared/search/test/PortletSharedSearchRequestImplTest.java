/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.portlet.shared.search.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactory;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.search.filter.ComplexQueryPart;
import com.liferay.portal.search.searcher.SearchRequest;
import com.liferay.portal.search.searcher.SearchResponse;
import com.liferay.portal.search.sort.FieldSort;
import com.liferay.portal.search.web.internal.custom.filter.constants.CustomFilterPortletKeys;
import com.liferay.portal.search.web.internal.sort.constants.SortPortletKeys;
import com.liferay.portal.search.web.portlet.shared.search.PortletSharedSearchRequest;
import com.liferay.portal.search.web.portlet.shared.search.PortletSharedSearchResponse;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.portlet.PortletPreferences;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Georgel Pop
 */
@RunWith(Arquillian.class)
public class PortletSharedSearchRequestImplTest {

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
	public void testSearch() throws Exception {
		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			_group.getCompanyId(), true, "LPD-57283");

		_testSearchWithEmbeddedPortlet();
		_testSearchWithMasterLayout(
			DesignLibraryTestUtil.addDesignLibraryGroup(
				_group.getGroupId(), true));
		_testSearchWithMasterLayout(_group);
		_testSearchWithSortPortlet();
	}

	private void _addEmbeddedPortlet(
			String filterValue, Layout layout, String portletId)
		throws Exception {

		_portletPreferencesFactory.getLayoutPortletSetup(
			layout, portletId, null);

		PortletPreferences portletPreferences =
			_portletPreferencesFactory.getLayoutPortletSetup(
				layout.getCompanyId(), layout.getGroupId(),
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT,
				PortletKeys.PREFS_PLID_SHARED, portletId, null);

		portletPreferences.setValue(
			"filterField", RandomTestUtil.randomString());
		portletPreferences.setValue("filterValue", filterValue);

		portletPreferences.store();
	}

	private Layout _addLayout(
			Group masterLayoutGroup,
			LayoutPageTemplateEntry masterLayoutPageTemplateEntry)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		draftLayout = _layoutLocalService.updateMasterLayoutPageTemplateEntry(
			draftLayout.getGroupId(), draftLayout.isPrivateLayout(),
			draftLayout.getLayoutId(),
			masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			masterLayoutGroup.getExternalReferenceCode());

		return _layoutLocalService.copyLayoutContent(draftLayout, layout);
	}

	private String _addPortletToLayout(Layout layout, String portletName)
		throws Exception {

		JSONObject jsonObject = ContentLayoutTestUtil.addPortletToLayout(
			layout, portletName);

		JSONObject fragmentEntryLinkJSONObject = jsonObject.getJSONObject(
			"fragmentEntryLink");

		JSONObject editableValuesJSONObject =
			fragmentEntryLinkJSONObject.getJSONObject("editableValues");

		return PortletIdCodec.encode(
			editableValuesJSONObject.getString("portletId"),
			editableValuesJSONObject.getString("instanceId"));
	}

	private void _assertFilterValue(String expectedFilterValue, Layout layout)
		throws Exception {

		SearchRequest searchRequest = _getSearchRequest(layout);

		Assert.assertEquals(
			Collections.singletonList(expectedFilterValue),
			TransformUtil.transform(
				searchRequest.getComplexQueryParts(),
				ComplexQueryPart::getValue));
	}

	private void _assertSortField(String expectedField, Layout layout)
		throws Exception {

		SearchRequest searchRequest = _getSearchRequest(layout);

		Assert.assertEquals(
			Collections.singletonList(expectedField),
			TransformUtil.transform(
				searchRequest.getSorts(),
				sort -> {
					FieldSort fieldSort = (FieldSort)sort;

					return fieldSort.getField();
				}));
	}

	private SearchRequest _getSearchRequest(Layout layout) throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			ContentLayoutTestUtil.getMockHttpServletRequest(
				_companyLocalService.getCompany(_group.getCompanyId()), _group,
				layout);

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest(mockHttpServletRequest);

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY,
			mockHttpServletRequest.getAttribute(WebKeys.THEME_DISPLAY));

		PortletSharedSearchResponse portletSharedSearchResponse =
			_portletSharedSearchRequest.search(mockLiferayPortletRenderRequest);

		SearchResponse searchResponse =
			portletSharedSearchResponse.getSearchResponse();

		return searchResponse.getRequest();
	}

	private void _testSearchWithEmbeddedPortlet() throws Exception {
		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			_group.getGroupId(), true);

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		String portletId = PortletIdCodec.encode(
			CustomFilterPortletKeys.CUSTOM_FILTER,
			PortletIdCodec.generateInstanceId());

		_addEmbeddedPortlet(
			RandomTestUtil.randomString(),
			_layoutLocalService.getLayout(
				masterLayoutPageTemplateEntry.getPlid()),
			portletId);

		Layout layout = _addLayout(
			designLibraryGroup, masterLayoutPageTemplateEntry);
		String filterValue = RandomTestUtil.randomString();

		_addEmbeddedPortlet(filterValue, layout, portletId);

		_assertFilterValue(filterValue, layout);
	}

	private void _testSearchWithMasterLayout(Group masterLayoutGroup)
		throws Exception {

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				masterLayoutGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		Layout masterLayout = _layoutLocalService.getLayout(
			masterLayoutPageTemplateEntry.getPlid());

		Layout masterDraftLayout = masterLayout.fetchDraftLayout();

		PortletPreferences portletPreferences =
			_portletPreferencesFactory.getPortletSetup(
				masterDraftLayout,
				_addPortletToLayout(
					masterDraftLayout, CustomFilterPortletKeys.CUSTOM_FILTER),
				null);

		portletPreferences.setValue(
			"filterField", RandomTestUtil.randomString());

		String filterValue = RandomTestUtil.randomString();

		portletPreferences.setValue("filterValue", filterValue);

		portletPreferences.store();

		String field = RandomTestUtil.randomString();

		_updateSortField(
			field, masterDraftLayout,
			_addPortletToLayout(masterDraftLayout, SortPortletKeys.SORT));

		ContentLayoutTestUtil.publishLayout(masterDraftLayout, masterLayout);

		Layout layout = _addLayout(
			masterLayoutGroup, masterLayoutPageTemplateEntry);

		ContentLayoutTestUtil.getRenderLayoutHTML(
			layout, _layoutServiceContextHelper, _layoutStructureProvider,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));

		_assertFilterValue(filterValue, layout);
		_assertSortField(field, layout);
	}

	private void _testSearchWithSortPortlet() throws Exception {
		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			_group.getGroupId(), true);

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		Layout masterLayout = _layoutLocalService.getLayout(
			masterLayoutPageTemplateEntry.getPlid());

		Layout masterDraftLayout = masterLayout.fetchDraftLayout();

		String field1 = RandomTestUtil.randomString();
		String portletId = _addPortletToLayout(
			masterDraftLayout, SortPortletKeys.SORT);

		_updateSortField(field1, masterDraftLayout, portletId);

		ContentLayoutTestUtil.publishLayout(masterDraftLayout, masterLayout);

		Layout layout = _addLayout(
			designLibraryGroup, masterLayoutPageTemplateEntry);

		_assertSortField(field1, layout);

		ContentLayoutTestUtil.getRenderLayoutHTML(
			layout, _layoutServiceContextHelper, _layoutStructureProvider,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));

		_assertSortField(field1, layout);

		String field2 = RandomTestUtil.randomString();

		_updateSortField(field2, masterDraftLayout, portletId);

		ContentLayoutTestUtil.publishLayout(masterDraftLayout, masterLayout);

		_assertSortField(field2, layout);
	}

	private void _updateSortField(String field, Layout layout, String portletId)
		throws Exception {

		PortletPreferences portletPreferences =
			_portletPreferencesFactory.getPortletSetup(layout, portletId, null);

		portletPreferences.setValue(
			"fields",
			JSONUtil.putAll(
				JSONUtil.put(
					"field", field
				).put(
					"label", RandomTestUtil.randomString()
				)
			).toString());

		portletPreferences.store();
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutServiceContextHelper _layoutServiceContextHelper;

	@Inject
	private LayoutStructureProvider _layoutStructureProvider;

	@Inject
	private PortletPreferencesFactory _portletPreferencesFactory;

	@Inject
	private PortletSharedSearchRequest _portletSharedSearchRequest;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}