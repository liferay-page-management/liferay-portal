/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTProcessLocalService;
import com.liferay.layout.seo.constants.LayoutSEOStructuredDataConstants;
import com.liferay.layout.seo.exception.LayoutSEOStructuredDataDataException;
import com.liferay.layout.seo.exception.LayoutSEOStructuredDataTypeException;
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
					layout.getPlid(),
					JSONUtil.put(
						"type", "Article"
					).toString(),
					LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE,
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId()));

		Assert.assertEquals(
			TestPropsValues.getCompanyId(),
			layoutSEOStructuredData.getCompanyId());
		Assert.assertEquals(
			TestPropsValues.getGroupId(), layoutSEOStructuredData.getGroupId());
		Assert.assertEquals(
			JSONUtil.put(
				"type", "Article"
			).toString(),
			layoutSEOStructuredData.getData());

		LayoutSEOStructuredData updatedLayoutSEOStructuredData =
			_layoutSEOStructuredDataLocalService.
				addOrUpdateLayoutSEOStructuredData(
					TestPropsValues.getUserId(), TestPropsValues.getGroupId(),
					layout.getPlid(),
					JSONUtil.put(
						"type", "Event"
					).toString(),
					LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE,
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId()));

		Assert.assertEquals(
			layoutSEOStructuredData.getLayoutSEOStructuredDataId(),
			updatedLayoutSEOStructuredData.getLayoutSEOStructuredDataId());

		Assert.assertEquals(
			JSONUtil.put(
				"type", "Event"
			).toString(),
			_getData(
				layout.getPlid(),
				LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE));
	}

	@Test
	public void testAddOrUpdateLayoutSEOStructuredDataInCTCollection()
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
					layout.getPlid(),
					JSONUtil.put(
						"type", "Event"
					).toString(),
					LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE,
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId()));

			Assert.assertEquals(
				JSONUtil.put(
					"type", "Event"
				).toString(),
				_getData(
					layout.getPlid(),
					LayoutSEOStructuredDataConstants.
						TYPE_DISPLAY_PAGE_TEMPLATE));
		}

		Assert.assertNull(
			_layoutSEOStructuredDataLocalService.fetchLayoutSEOStructuredData(
				TestPropsValues.getCompanyId(), layout.getPlid(),
				LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE));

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
			_getData(
				layout.getPlid(),
				LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE));

		_ctCollectionLocalService.deleteCTCollection(ctCollection);
	}

	@Test
	public void testAddOrUpdateLayoutSEOStructuredDataWithDifferentTypes()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			TestPropsValues.getGroupId());

		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), 0, layout.getPlid(),
			JSONUtil.put(
				"type", "Article"
			).toString(),
			LayoutSEOStructuredDataConstants.TYPE_OBJECT_DEFINITION,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));
		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), TestPropsValues.getGroupId(),
			layout.getPlid(),
			JSONUtil.put(
				"type", "Event"
			).toString(),
			LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		Assert.assertEquals(
			JSONUtil.put(
				"type", "Article"
			).toString(),
			_getData(
				layout.getPlid(),
				LayoutSEOStructuredDataConstants.TYPE_OBJECT_DEFINITION));
		Assert.assertEquals(
			JSONUtil.put(
				"type", "Event"
			).toString(),
			_getData(
				layout.getPlid(),
				LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE));

		_layoutSEOStructuredDataLocalService.deleteLayoutSEOStructuredData(
			TestPropsValues.getCompanyId(), layout.getPlid(),
			LayoutSEOStructuredDataConstants.TYPE_OBJECT_DEFINITION);
	}

	@Test
	public void testAddOrUpdateLayoutSEOStructuredDataWithInvalidData()
		throws Exception {

		LayoutSEOStructuredDataDataException
			layoutSEOStructuredDataDataException = Assert.assertThrows(
				LayoutSEOStructuredDataDataException.class,
				() ->
					_layoutSEOStructuredDataLocalService.
						addOrUpdateLayoutSEOStructuredData(
							TestPropsValues.getUserId(),
							TestPropsValues.getGroupId(),
							RandomTestUtil.randomLong(), "{\"type\": ",
							LayoutSEOStructuredDataConstants.
								TYPE_DISPLAY_PAGE_TEMPLATE,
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
						RandomTestUtil.randomLong(), null,
						LayoutSEOStructuredDataConstants.
							TYPE_DISPLAY_PAGE_TEMPLATE,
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
						RandomTestUtil.randomLong(),
						JSONUtil.put(
							"type", "Thing"
						).toString(),
						LayoutSEOStructuredDataConstants.
							TYPE_DISPLAY_PAGE_TEMPLATE,
						ServiceContextTestUtil.getServiceContext(
							TestPropsValues.getGroupId())));

		Assert.assertEquals(
			"Invalid Schema.org type Thing",
			layoutSEOStructuredDataDataException.getMessage());
	}

	@Test
	public void testAddOrUpdateLayoutSEOStructuredDataWithInvalidProperties()
		throws Exception {

		_testAddOrUpdateLayoutSEOStructuredDataWithInvalidProperties(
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
			"Property headline must have a field key or a value");
		_testAddOrUpdateLayoutSEOStructuredDataWithInvalidProperties(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.put(JSONUtil.put("name", "headline"))
			).put(
				"type", "Article"
			),
			"Property headline must have a field key or a value");
		_testAddOrUpdateLayoutSEOStructuredDataWithInvalidProperties(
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
		_testAddOrUpdateLayoutSEOStructuredDataWithInvalidProperties(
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
		_testAddOrUpdateLayoutSEOStructuredDataWithInvalidProperties(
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
					))
			).put(
				"type", "Event"
			),
			"Invalid property headline");
	}

	@Test
	public void testAddOrUpdateLayoutSEOStructuredDataWithInvalidType() {
		LayoutSEOStructuredDataTypeException
			layoutSEOStructuredDataTypeException = Assert.assertThrows(
				LayoutSEOStructuredDataTypeException.class,
				() ->
					_layoutSEOStructuredDataLocalService.
						addOrUpdateLayoutSEOStructuredData(
							TestPropsValues.getUserId(),
							TestPropsValues.getGroupId(),
							RandomTestUtil.randomLong(),
							JSONUtil.put(
								"type", "Article"
							).toString(),
							0,
							ServiceContextTestUtil.getServiceContext(
								TestPropsValues.getGroupId())));

		Assert.assertEquals(
			"Invalid type 0",
			layoutSEOStructuredDataTypeException.getMessage());
	}

	@Test
	public void testAddOrUpdateLayoutSEOStructuredDataWithProperties()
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
						))
				))
		).put(
			"type", "Event"
		).toString();

		LayoutSEOStructuredData layoutSEOStructuredData =
			_layoutSEOStructuredDataLocalService.
				addOrUpdateLayoutSEOStructuredData(
					TestPropsValues.getUserId(), 0, RandomTestUtil.randomLong(),
					dataJSON,
					LayoutSEOStructuredDataConstants.TYPE_OBJECT_DEFINITION,
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId()));

		Assert.assertEquals(dataJSON, layoutSEOStructuredData.getData());

		_layoutSEOStructuredDataLocalService.deleteLayoutSEOStructuredData(
			layoutSEOStructuredData);
	}

	@Test
	public void testDeleteLayoutSEOStructuredData() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(
			TestPropsValues.getGroupId());

		_layoutSEOStructuredDataLocalService.addOrUpdateLayoutSEOStructuredData(
			TestPropsValues.getUserId(), TestPropsValues.getGroupId(),
			layout.getPlid(),
			JSONUtil.put(
				"type", "Article"
			).toString(),
			LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		_layoutSEOStructuredDataLocalService.deleteLayoutSEOStructuredData(
			TestPropsValues.getCompanyId(), layout.getPlid(),
			LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE);

		Assert.assertNull(
			_layoutSEOStructuredDataLocalService.fetchLayoutSEOStructuredData(
				TestPropsValues.getCompanyId(), layout.getPlid(),
				LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE));
		Assert.assertNull(
			_layoutSEOStructuredDataLocalService.deleteLayoutSEOStructuredData(
				TestPropsValues.getCompanyId(), layout.getPlid(),
				LayoutSEOStructuredDataConstants.TYPE_DISPLAY_PAGE_TEMPLATE));
	}

	private String _getData(long classPK, int type) throws Exception {
		LayoutSEOStructuredData layoutSEOStructuredData =
			_layoutSEOStructuredDataLocalService.fetchLayoutSEOStructuredData(
				TestPropsValues.getCompanyId(), classPK, type);

		return layoutSEOStructuredData.getData();
	}

	private void _testAddOrUpdateLayoutSEOStructuredDataWithInvalidProperties(
		JSONObject jsonObject, String message) {

		LayoutSEOStructuredDataDataException
			layoutSEOStructuredDataDataException = Assert.assertThrows(
				LayoutSEOStructuredDataDataException.class,
				() ->
					_layoutSEOStructuredDataLocalService.
						addOrUpdateLayoutSEOStructuredData(
							TestPropsValues.getUserId(), 0,
							RandomTestUtil.randomLong(), jsonObject.toString(),
							LayoutSEOStructuredDataConstants.
								TYPE_OBJECT_DEFINITION,
							ServiceContextTestUtil.getServiceContext(
								TestPropsValues.getGroupId())));

		Assert.assertEquals(
			message, layoutSEOStructuredDataDataException.getMessage());
	}

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private CTProcessLocalService _ctProcessLocalService;

	@Inject
	private LayoutSEOStructuredDataLocalService
		_layoutSEOStructuredDataLocalService;

}