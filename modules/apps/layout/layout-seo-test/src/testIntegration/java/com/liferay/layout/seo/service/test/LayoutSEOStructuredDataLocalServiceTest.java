/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTProcessLocalService;
import com.liferay.layout.seo.exception.LayoutSEOStructuredDataDataException;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.service.LayoutSEOStructuredDataLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Mikel Lorza
 */
@RunWith(Arquillian.class)
public class LayoutSEOStructuredDataLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testAddOrUpdateLayoutSEOStructuredData() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(
			TestPropsValues.getGroupId());

		LayoutSEOStructuredData layoutSEOStructuredData =
			_layoutSEOStructuredDataLocalService.
				addOrUpdateLayoutSEOStructuredData(
					TestPropsValues.getUserId(), TestPropsValues.getGroupId(),
					_portal.getClassNameId(Layout.class), layout.getPlid(),
					JSONUtil.put(
						"type", "Article"
					).toString(),
					true,
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId()));

		Assert.assertEquals(
			TestPropsValues.getCompanyId(),
			layoutSEOStructuredData.getCompanyId());
		Assert.assertEquals(
			JSONUtil.put(
				"type", "Article"
			).toString(),
			layoutSEOStructuredData.getData());
		Assert.assertTrue(layoutSEOStructuredData.isEnabled());
		Assert.assertEquals(
			TestPropsValues.getGroupId(), layoutSEOStructuredData.getGroupId());

		LayoutSEOStructuredData updatedLayoutSEOStructuredData =
			_layoutSEOStructuredDataLocalService.
				addOrUpdateLayoutSEOStructuredData(
					TestPropsValues.getUserId(), TestPropsValues.getGroupId(),
					_portal.getClassNameId(Layout.class), layout.getPlid(),
					JSONUtil.put(
						"type", "Event"
					).toString(),
					false,
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId()));

		Assert.assertEquals(
			JSONUtil.put(
				"type", "Event"
			).toString(),
			_getData(_portal.getClassNameId(Layout.class), layout.getPlid()));
		Assert.assertFalse(updatedLayoutSEOStructuredData.isEnabled());
		Assert.assertEquals(
			layoutSEOStructuredData.getLayoutSEOStructuredDataId(),
			updatedLayoutSEOStructuredData.getLayoutSEOStructuredDataId());

		_testAddOrUpdateLayoutSEOStructuredDataInCTCollection();
		_testAddOrUpdateLayoutSEOStructuredDataWithDifferentClassNameIds();
		_testAddOrUpdateLayoutSEOStructuredDataWithInvalidData();
		_testAddOrUpdateLayoutSEOStructuredDataWithInvalidProperties();
		_testAddOrUpdateLayoutSEOStructuredDataWithProperties();
	}

	@Test
	public void testDeleteLayoutSEOStructuredData() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(
			TestPropsValues.getGroupId());

		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), TestPropsValues.getGroupId(),
			_portal.getClassNameId(Layout.class), layout.getPlid(),
			JSONUtil.put(
				"type", "Article"
			).toString(),
			true,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		_layoutSEOStructuredDataLocalService.deleteLayoutSEOStructuredData(
			TestPropsValues.getCompanyId(),
			_portal.getClassNameId(Layout.class), layout.getPlid());

		Assert.assertNull(
			_layoutSEOStructuredDataLocalService.fetchLayoutSEOStructuredData(
				TestPropsValues.getCompanyId(),
				_portal.getClassNameId(Layout.class), layout.getPlid()));
		Assert.assertNull(
			_layoutSEOStructuredDataLocalService.deleteLayoutSEOStructuredData(
				TestPropsValues.getCompanyId(),
				_portal.getClassNameId(Layout.class), layout.getPlid()));
	}

	private void _assertAddOrUpdateLayoutSEOStructuredDataThrows(
		JSONObject jsonObject, String message) {

		LayoutSEOStructuredDataDataException
			layoutSEOStructuredDataDataException = Assert.assertThrows(
				LayoutSEOStructuredDataDataException.class,
				() ->
					_layoutSEOStructuredDataLocalService.
						addOrUpdateLayoutSEOStructuredData(
							TestPropsValues.getUserId(), 0,
							RandomTestUtil.randomLong(),
							RandomTestUtil.randomLong(), jsonObject.toString(),
							true,
							ServiceContextTestUtil.getServiceContext(
								TestPropsValues.getGroupId())));

		Assert.assertEquals(
			message, layoutSEOStructuredDataDataException.getMessage());
	}

	private String _getData(long classNameId, long classPK) throws Exception {
		LayoutSEOStructuredData layoutSEOStructuredData =
			_layoutSEOStructuredDataLocalService.fetchLayoutSEOStructuredData(
				TestPropsValues.getCompanyId(), classNameId, classPK);

		return layoutSEOStructuredData.getData();
	}

	private void _testAddOrUpdateLayoutSEOStructuredDataInCTCollection()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			TestPropsValues.getGroupId());

		CTCollection ctCollection = _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, RandomTestUtil.randomString(), null);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_layoutSEOStructuredDataLocalService.
				addOrUpdateLayoutSEOStructuredData(
					TestPropsValues.getUserId(), TestPropsValues.getGroupId(),
					_portal.getClassNameId(Layout.class), layout.getPlid(),
					JSONUtil.put(
						"type", "Event"
					).toString(),
					true,
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId()));

			Assert.assertEquals(
				JSONUtil.put(
					"type", "Event"
				).toString(),
				_getData(
					_portal.getClassNameId(Layout.class), layout.getPlid()));
		}

		Assert.assertNull(
			_layoutSEOStructuredDataLocalService.fetchLayoutSEOStructuredData(
				TestPropsValues.getCompanyId(),
				_portal.getClassNameId(Layout.class), layout.getPlid()));

		_ctProcessLocalService.addCTProcess(
			ctCollection.getUserId(), ctCollection.getCtCollectionId());

		ctCollection = _ctCollectionLocalService.getCTCollection(
			ctCollection.getCtCollectionId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, ctCollection.getStatus());

		Assert.assertEquals(
			JSONUtil.put(
				"type", "Event"
			).toString(),
			_getData(_portal.getClassNameId(Layout.class), layout.getPlid()));

		_ctCollectionLocalService.deleteCTCollection(ctCollection);
	}

	private void _testAddOrUpdateLayoutSEOStructuredDataWithDifferentClassNameIds()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			TestPropsValues.getGroupId());

		long classNameId = RandomTestUtil.randomLong();

		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), 0, classNameId, layout.getPlid(),
			JSONUtil.put(
				"type", "Article"
			).toString(),
			true,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), TestPropsValues.getGroupId(),
			_portal.getClassNameId(Layout.class), layout.getPlid(),
			JSONUtil.put(
				"type", "Event"
			).toString(),
			true,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		Assert.assertEquals(
			JSONUtil.put(
				"type", "Article"
			).toString(),
			_getData(classNameId, layout.getPlid()));
		Assert.assertEquals(
			JSONUtil.put(
				"type", "Event"
			).toString(),
			_getData(_portal.getClassNameId(Layout.class), layout.getPlid()));

		_layoutSEOStructuredDataLocalService.deleteLayoutSEOStructuredData(
			TestPropsValues.getCompanyId(), classNameId, layout.getPlid());
	}

	private void _testAddOrUpdateLayoutSEOStructuredDataWithInvalidData()
		throws Exception {

		LayoutSEOStructuredDataDataException
			layoutSEOStructuredDataDataException = Assert.assertThrows(
				LayoutSEOStructuredDataDataException.class,
				() ->
					_layoutSEOStructuredDataLocalService.
						addOrUpdateLayoutSEOStructuredData(
							TestPropsValues.getUserId(),
							TestPropsValues.getGroupId(),
							_portal.getClassNameId(Layout.class),
							RandomTestUtil.randomLong(), "{\"type\": ", true,
							ServiceContextTestUtil.getServiceContext(
								TestPropsValues.getGroupId())));

		Assert.assertTrue(
			layoutSEOStructuredDataDataException.getCause() instanceof
				JSONException);

		layoutSEOStructuredDataDataException = Assert.assertThrows(
			LayoutSEOStructuredDataDataException.class,
			() ->
				_layoutSEOStructuredDataLocalService.
					addOrUpdateLayoutSEOStructuredData(
						TestPropsValues.getUserId(),
						TestPropsValues.getGroupId(),
						_portal.getClassNameId(Layout.class),
						RandomTestUtil.randomLong(), null, true,
						ServiceContextTestUtil.getServiceContext(
							TestPropsValues.getGroupId())));

		Assert.assertEquals(
			"Data is null", layoutSEOStructuredDataDataException.getMessage());

		layoutSEOStructuredDataDataException = Assert.assertThrows(
			LayoutSEOStructuredDataDataException.class,
			() ->
				_layoutSEOStructuredDataLocalService.
					addOrUpdateLayoutSEOStructuredData(
						TestPropsValues.getUserId(),
						TestPropsValues.getGroupId(),
						_portal.getClassNameId(Layout.class),
						RandomTestUtil.randomLong(),
						JSONUtil.put(
							"type", "Thing"
						).toString(),
						true,
						ServiceContextTestUtil.getServiceContext(
							TestPropsValues.getGroupId())));

		Assert.assertEquals(
			"Invalid Schema.org type Thing",
			layoutSEOStructuredDataDataException.getMessage());
	}

	private void _testAddOrUpdateLayoutSEOStructuredDataWithInvalidProperties()
		throws Exception {

		_assertAddOrUpdateLayoutSEOStructuredDataThrows(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.put(
					JSONUtil.put(
						"fieldKey", "title"
					).put(
						"name", "headline"
					).put(
						"value", "Headline"
					))
			).put(
				"type", "Article"
			),
			"Property headline must have either a field key or a value");
		_assertAddOrUpdateLayoutSEOStructuredDataThrows(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.put(
					JSONUtil.put(
						"fieldKey", "title"
					).put(
						"name", "location"
					).put(
						"structuredDataProperties",
						JSONUtil.put(
							JSONUtil.put(
								"fieldKey", "place"
							).put(
								"name", "name"
							))
					))
			).put(
				"type", "Event"
			),
			"Property location must not have a field key or a value");
		_assertAddOrUpdateLayoutSEOStructuredDataThrows(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.put(
					JSONUtil.put(
						"fieldKey", "title"
					).put(
						"name", "name"
					).put(
						"type", "Text"
					))
			).put(
				"type", "Event"
			),
			"Property name must not have a type");
		_assertAddOrUpdateLayoutSEOStructuredDataThrows(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.put(
					JSONUtil.put(
						"fieldKey", "title"
					).put(
						"name", "unknown"
					))
			).put(
				"type", "Article"
			),
			"Invalid property unknown");
		_assertAddOrUpdateLayoutSEOStructuredDataThrows(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.put(
					JSONUtil.put(
						"fieldKey", "title"
					).put(
						"name", "url"
					))
			).put(
				"type", "Article"
			),
			"Invalid system property url");
		_assertAddOrUpdateLayoutSEOStructuredDataThrows(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.put(JSONUtil.put("name", "headline"))
			).put(
				"type", "Article"
			),
			"Property headline must have either a field key or a value");
		_assertAddOrUpdateLayoutSEOStructuredDataThrows(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.put(
					JSONUtil.put(
						"name", "location"
					).put(
						"structuredDataProperties",
						JSONUtil.put(
							JSONUtil.put(
								"fieldKey", "title"
							).put(
								"name", "headline"
							))
					).put(
						"type", "Place"
					))
			).put(
				"type", "Event"
			),
			"Invalid property headline");
		_assertAddOrUpdateLayoutSEOStructuredDataThrows(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.put(
					JSONUtil.put(
						"name", "location"
					).put(
						"structuredDataProperties",
						JSONUtil.put(
							JSONUtil.put(
								"fieldKey", "title"
							).put(
								"name", "name"
							))
					))
			).put(
				"type", "Event"
			),
			"Property location must have a type");
		_assertAddOrUpdateLayoutSEOStructuredDataThrows(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.put(
					JSONUtil.put(
						"name", "location"
					).put(
						"structuredDataProperties",
						JSONUtil.put(
							JSONUtil.put(
								"fieldKey", "title"
							).put(
								"name", "name"
							))
					).put(
						"type", "VirtualLocation"
					))
			).put(
				"type", "Event"
			),
			"Invalid type VirtualLocation for property location");
		_assertAddOrUpdateLayoutSEOStructuredDataThrows(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.putAll(
					JSONUtil.put(
						"fieldKey", "title"
					).put(
						"name", "headline"
					),
					JSONUtil.put(
						"name", "headline"
					).put(
						"value", "Headline"
					))
			).put(
				"type", "Article"
			),
			"Duplicate property headline");
	}

	private void _testAddOrUpdateLayoutSEOStructuredDataWithProperties()
		throws Exception {

		String dataJSON = JSONUtil.put(
			"structuredDataProperties",
			JSONUtil.putAll(
				JSONUtil.put(
					"fieldKey", "title"
				).put(
					"name", "name"
				),
				JSONUtil.put(
					"name", "location"
				).put(
					"structuredDataProperties",
					JSONUtil.put(
						JSONUtil.put(
							"name", "address"
						).put(
							"structuredDataProperties",
							JSONUtil.put(
								JSONUtil.put(
									"name", "addressCountry"
								).put(
									"value", "Spain"
								))
						).put(
							"type", "PostalAddress"
						))
				).put(
					"type", "Place"
				))
		).put(
			"type", "Event"
		).toString();

		LayoutSEOStructuredData layoutSEOStructuredData =
			_layoutSEOStructuredDataLocalService.
				addOrUpdateLayoutSEOStructuredData(
					TestPropsValues.getUserId(), 0, RandomTestUtil.randomLong(),
					RandomTestUtil.randomLong(), dataJSON, true,
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId()));

		Assert.assertEquals(dataJSON, layoutSEOStructuredData.getData());

		_layoutSEOStructuredDataLocalService.deleteLayoutSEOStructuredData(
			layoutSEOStructuredData);
	}

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private CTProcessLocalService _ctProcessLocalService;

	@Inject
	private LayoutSEOStructuredDataLocalService
		_layoutSEOStructuredDataLocalService;

	@Inject
	private Portal _portal;

}