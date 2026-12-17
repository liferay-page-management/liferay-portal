/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.internal.upgrade.v6_2_3.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.test.util.BaseCTUpgradeProcessTestCase;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRel;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.structure.FragmentDropZoneLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.dao.orm.EntityCache;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.change.tracking.CTModel;
import com.liferay.portal.kernel.service.change.tracking.CTService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Ben Demetrius
 */
@RunWith(Arquillian.class)
public class LayoutPageTemplateStructureRelUpgradeProcessTest
	extends BaseCTUpgradeProcessTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypeContentLayout(_group);

		_defaultSegmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				_layout.getPlid());

		_fragmentEntryLink = ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			"{}", StringPool.BLANK, StringPool.BLANK, null, null,
			StringBundler.concat(
				"<lfr-drop-zone data-lfr-drop-zone-id=\"",
				"${fragmentEntryLinkNamespace}-drop-zone\"></lfr-drop-zone>",
				"<lfr-drop-zone data-lfr-drop-zone-id=\"",
				"dyn-${fragmentEntryLinkNamespace}\"></lfr-drop-zone>",
				"<lfr-drop-zone data-lfr-drop-zone-id=\"",
				"${fragmentEntryLinkNamespace}-deleted\"></lfr-drop-zone>",
				"<lfr-drop-zone data-lfr-drop-zone-id=\"main-drop-zone\">",
				"</lfr-drop-zone>"),
			StringPool.BLANK, _layout, null, _defaultSegmentsExperienceId,
			FragmentConstants.TYPE_COMPONENT);

		_oldNamespace = StringUtil.randomId();

		while (_oldNamespace.equals(_fragmentEntryLink.getNamespace())) {
			_oldNamespace = StringUtil.randomId();
		}
	}

	@Test
	@TestInfo("LPD-120608")
	public void testUpgrade() throws Exception {
		String namespace = _fragmentEntryLink.getNamespace();

		List<String> fragmentDropZoneItemIds = _addFragmentDropZones(
			List.of(_oldNamespace + "-deleted", _oldNamespace + "-drop-zone"),
			_oldNamespace + "-deleted", _oldNamespace + "-drop-zone",
			namespace + "-drop-zone", "dyn-" + _oldNamespace, "main-drop-zone",
			"dz-1");

		runUpgrade();

		LayoutStructure layoutStructure = _getLayoutStructure();

		Assert.assertEquals(
			List.of(
				namespace + "-deleted", _oldNamespace + "-drop-zone",
				namespace + "-drop-zone", "dyn-" + namespace, "main-drop-zone",
				"dz-1"),
			TransformUtil.transform(
				fragmentDropZoneItemIds,
				fragmentDropZoneItemId -> {
					FragmentDropZoneLayoutStructureItem
						fragmentDropZoneLayoutStructureItem =
							(FragmentDropZoneLayoutStructureItem)
								layoutStructure.getLayoutStructureItem(
									fragmentDropZoneItemId);

					return fragmentDropZoneLayoutStructureItem.
						getFragmentDropZoneId();
				}));
	}

	@Override
	protected CTModel<?> addCTModel() throws Exception {
		_addFragmentDropZones(List.of(), _oldNamespace + "-drop-zone");

		return _getLayoutPageTemplateStructureRel();
	}

	@Override
	protected CTService<?> getCTService() {
		return _layoutPageTemplateStructureRelLocalService;
	}

	@Override
	protected void runUpgrade() throws Exception {
		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.layout.page.template.internal.upgrade.v6_2_3." +
				"LayoutPageTemplateStructureRelUpgradeProcess");

		upgradeProcess.upgrade();

		_entityCache.clearCache();
		_multiVMPool.clear();
	}

	@Override
	protected CTModel<?> updateCTModel(CTModel<?> ctModel) throws Exception {
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel =
			(LayoutPageTemplateStructureRel)ctModel;

		LayoutStructure layoutStructure = LayoutStructure.of(
			layoutPageTemplateStructureRel.getData());

		_addFragmentDropZone(layoutStructure, "dyn-" + _oldNamespace);

		layoutPageTemplateStructureRel.setData(layoutStructure.toString());

		return _layoutPageTemplateStructureRelLocalService.
			updateLayoutPageTemplateStructureRel(
				layoutPageTemplateStructureRel);
	}

	private String _addFragmentDropZone(
		LayoutStructure layoutStructure, String fragmentDropZoneId) {

		LayoutStructureItem layoutStructureItem =
			layoutStructure.getLayoutStructureItemByFragmentEntryLinkId(
				_fragmentEntryLink.getFragmentEntryLinkId());

		FragmentDropZoneLayoutStructureItem
			fragmentDropZoneLayoutStructureItem =
				(FragmentDropZoneLayoutStructureItem)
					layoutStructure.addFragmentDropZoneLayoutStructureItem(
						layoutStructureItem.getItemId(), 0);

		fragmentDropZoneLayoutStructureItem.setFragmentDropZoneId(
			fragmentDropZoneId);

		return fragmentDropZoneLayoutStructureItem.getItemId();
	}

	private List<String> _addFragmentDropZones(
			List<String> deletedFragmentDropZoneIds,
			String... fragmentDropZoneIds)
		throws Exception {

		List<String> fragmentDropZoneItemIds = new ArrayList<>();

		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel =
			_getLayoutPageTemplateStructureRel();

		LayoutStructure layoutStructure = LayoutStructure.of(
			layoutPageTemplateStructureRel.getData());

		List<String> deletedFragmentDropZoneItemIds = new ArrayList<>();

		for (String fragmentDropZoneId : fragmentDropZoneIds) {
			String fragmentDropZoneItemId = _addFragmentDropZone(
				layoutStructure, fragmentDropZoneId);

			fragmentDropZoneItemIds.add(fragmentDropZoneItemId);

			if (!deletedFragmentDropZoneIds.contains(fragmentDropZoneId)) {
				continue;
			}

			deletedFragmentDropZoneItemIds.add(fragmentDropZoneItemId);
		}

		if (!deletedFragmentDropZoneItemIds.isEmpty()) {
			layoutStructure.markLayoutStructureItemForDeletion(
				deletedFragmentDropZoneItemIds, List.of());
		}

		layoutPageTemplateStructureRel.setData(layoutStructure.toString());

		_layoutPageTemplateStructureRelLocalService.
			updateLayoutPageTemplateStructureRel(
				layoutPageTemplateStructureRel);

		return fragmentDropZoneItemIds;
	}

	private LayoutPageTemplateStructureRel
		_getLayoutPageTemplateStructureRel() {

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					_group.getGroupId(), _layout.getPlid());

		return _layoutPageTemplateStructureRelLocalService.
			fetchLayoutPageTemplateStructureRel(
				layoutPageTemplateStructure.getLayoutPageTemplateStructureId(),
				_defaultSegmentsExperienceId);
	}

	private LayoutStructure _getLayoutStructure() {
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel =
			_getLayoutPageTemplateStructureRel();

		return LayoutStructure.of(layoutPageTemplateStructureRel.getData());
	}

	private long _defaultSegmentsExperienceId;

	@Inject
	private EntityCache _entityCache;

	private FragmentEntryLink _fragmentEntryLink;
	private Group _group;
	private Layout _layout;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Inject
	private LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService;

	@Inject
	private MultiVMPool _multiVMPool;

	private String _oldNamespace;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject(
		filter = "(&(component.name=com.liferay.layout.page.template.internal.upgrade.registry.LayoutPageTemplateServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}