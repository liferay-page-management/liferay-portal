/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.structured.data;

import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataProperty;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataType;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataTypeRegistry;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mikel Lorza
 */
@Component(service = LayoutSEOStructuredDataTypeRegistry.class)
public class LayoutSEOStructuredDataTypeRegistryImpl
	implements LayoutSEOStructuredDataTypeRegistry {

	@Override
	public LayoutSEOStructuredDataType getLayoutSEOStructuredDataType(
		String name) {

		return _layoutSEOStructuredDataTypes.get(name);
	}

	@Override
	public List<LayoutSEOStructuredDataType> getLayoutSEOStructuredDataTypes() {
		return new ArrayList<>(_layoutSEOStructuredDataTypes.values());
	}

	@Activate
	protected void activate() throws Exception {
		JSONArray layoutSEOStructuredDataTypesJSONArray =
			_jsonFactory.createJSONArray(
				StringUtil.read(
					getClass(), "dependencies/structured-data-types.json"));

		for (int i = 0; i < layoutSEOStructuredDataTypesJSONArray.length();
			 i++) {

			JSONObject layoutSEOStructuredDataTypeJSONObject =
				layoutSEOStructuredDataTypesJSONArray.getJSONObject(i);

			LayoutSEOStructuredDataType layoutSEOStructuredDataType =
				new LayoutSEOStructuredDataTypeImpl(
					layoutSEOStructuredDataTypeJSONObject,
					_getLayoutSEOStructuredDataProperties(
						layoutSEOStructuredDataTypeJSONObject.getJSONArray(
							"properties")));

			_layoutSEOStructuredDataTypes.put(
				layoutSEOStructuredDataType.getName(),
				layoutSEOStructuredDataType);
		}
	}

	private List<LayoutSEOStructuredDataProperty>
			_getLayoutSEOStructuredDataProperties(
				JSONArray layoutSEOStructuredDataPropertiesJSONArray)
		throws Exception {

		return Collections.unmodifiableList(
			JSONUtil.toList(
				layoutSEOStructuredDataPropertiesJSONArray,
				layoutSEOStructuredDataPropertyJSONObject ->
					new LayoutSEOStructuredDataPropertyImpl(
						JSONUtil.toStringList(
							layoutSEOStructuredDataPropertyJSONObject.
								getJSONArray("fieldTypes")),
						_getLayoutSEOStructuredDataProperties(
							layoutSEOStructuredDataPropertyJSONObject.
								getJSONArray("properties")),
						layoutSEOStructuredDataPropertyJSONObject.getString(
							"name"),
						layoutSEOStructuredDataPropertyJSONObject.getBoolean(
							"required"),
						layoutSEOStructuredDataPropertyJSONObject.getBoolean(
							"system"),
						layoutSEOStructuredDataPropertyJSONObject.getString(
							"type", null))));
	}

	@Reference
	private JSONFactory _jsonFactory;

	private final Map<String, LayoutSEOStructuredDataType>
		_layoutSEOStructuredDataTypes = new LinkedHashMap<>();

}