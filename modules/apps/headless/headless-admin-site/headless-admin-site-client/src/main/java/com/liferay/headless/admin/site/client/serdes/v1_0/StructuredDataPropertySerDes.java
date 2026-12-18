/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.site.client.serdes.v1_0;

import com.liferay.headless.admin.site.client.dto.v1_0.StructuredDataProperty;
import com.liferay.headless.admin.site.client.json.BaseJSONParser;

import jakarta.annotation.Generated;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * @author Rubén Pulido
 * @generated
 */
@Generated("")
public class StructuredDataPropertySerDes {

	public static StructuredDataProperty toDTO(String json) {
		StructuredDataPropertyJSONParser structuredDataPropertyJSONParser =
			new StructuredDataPropertyJSONParser();

		return structuredDataPropertyJSONParser.parseToDTO(json);
	}

	public static StructuredDataProperty[] toDTOs(String json) {
		StructuredDataPropertyJSONParser structuredDataPropertyJSONParser =
			new StructuredDataPropertyJSONParser();

		return structuredDataPropertyJSONParser.parseToDTOs(json);
	}

	public static String toJSON(StructuredDataProperty structuredDataProperty) {
		if (structuredDataProperty == null) {
			return "null";
		}

		StringBuilder sb = new StringBuilder();

		sb.append("{");

		if (structuredDataProperty.getFieldKey() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"fieldKey\": ");

			sb.append("\"");

			sb.append(_escape(structuredDataProperty.getFieldKey()));

			sb.append("\"");
		}

		if (structuredDataProperty.getName() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"name\": ");

			sb.append("\"");

			sb.append(_escape(structuredDataProperty.getName()));

			sb.append("\"");
		}

		if (structuredDataProperty.getStructuredDataProperties() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"structuredDataProperties\": ");

			sb.append("[");

			for (int i = 0;
				 i <
					 structuredDataProperty.
						 getStructuredDataProperties().length;
				 i++) {

				sb.append(
					String.valueOf(
						structuredDataProperty.getStructuredDataProperties()
							[i]));

				if ((i + 1) < structuredDataProperty.
						getStructuredDataProperties().length) {

					sb.append(", ");
				}
			}

			sb.append("]");
		}

		if (structuredDataProperty.getType() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"type\": ");

			sb.append("\"");

			sb.append(_escape(structuredDataProperty.getType()));

			sb.append("\"");
		}

		if (structuredDataProperty.getValue() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"value\": ");

			sb.append("\"");

			sb.append(_escape(structuredDataProperty.getValue()));

			sb.append("\"");
		}

		sb.append("}");

		return sb.toString();
	}

	public static Map<String, Object> toMap(String json) {
		StructuredDataPropertyJSONParser structuredDataPropertyJSONParser =
			new StructuredDataPropertyJSONParser();

		return structuredDataPropertyJSONParser.parseToMap(json);
	}

	public static Map<String, String> toMap(
		StructuredDataProperty structuredDataProperty) {

		if (structuredDataProperty == null) {
			return null;
		}

		Map<String, String> map = new TreeMap<>();

		if (structuredDataProperty.getFieldKey() == null) {
			map.put("fieldKey", null);
		}
		else {
			map.put(
				"fieldKey",
				String.valueOf(structuredDataProperty.getFieldKey()));
		}

		if (structuredDataProperty.getName() == null) {
			map.put("name", null);
		}
		else {
			map.put("name", String.valueOf(structuredDataProperty.getName()));
		}

		if (structuredDataProperty.getStructuredDataProperties() == null) {
			map.put("structuredDataProperties", null);
		}
		else {
			map.put(
				"structuredDataProperties",
				String.valueOf(
					structuredDataProperty.getStructuredDataProperties()));
		}

		if (structuredDataProperty.getType() == null) {
			map.put("type", null);
		}
		else {
			map.put("type", String.valueOf(structuredDataProperty.getType()));
		}

		if (structuredDataProperty.getValue() == null) {
			map.put("value", null);
		}
		else {
			map.put("value", String.valueOf(structuredDataProperty.getValue()));
		}

		return map;
	}

	public static class StructuredDataPropertyJSONParser
		extends BaseJSONParser<StructuredDataProperty> {

		@Override
		protected StructuredDataProperty createDTO() {
			return new StructuredDataProperty();
		}

		@Override
		protected StructuredDataProperty[] createDTOArray(int size) {
			return new StructuredDataProperty[size];
		}

		@Override
		protected boolean parseMaps(String jsonParserFieldName) {
			if (Objects.equals(jsonParserFieldName, "fieldKey")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "name")) {
				return false;
			}
			else if (Objects.equals(
						jsonParserFieldName, "structuredDataProperties")) {

				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "value")) {
				return false;
			}

			return false;
		}

		@Override
		protected void setField(
			StructuredDataProperty structuredDataProperty,
			String jsonParserFieldName, Object jsonParserFieldValue) {

			if (Objects.equals(jsonParserFieldName, "fieldKey")) {
				if (jsonParserFieldValue != null) {
					structuredDataProperty.setFieldKey(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "name")) {
				if (jsonParserFieldValue != null) {
					structuredDataProperty.setName(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(
						jsonParserFieldName, "structuredDataProperties")) {

				if (jsonParserFieldValue != null) {
					Object[] jsonParserFieldValues =
						(Object[])jsonParserFieldValue;

					StructuredDataProperty[] structuredDataPropertiesArray =
						new StructuredDataProperty
							[jsonParserFieldValues.length];

					for (int i = 0; i < structuredDataPropertiesArray.length;
						 i++) {

						structuredDataPropertiesArray[i] =
							StructuredDataPropertySerDes.toDTO(
								(String)jsonParserFieldValues[i]);
					}

					structuredDataProperty.setStructuredDataProperties(
						structuredDataPropertiesArray);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				if (jsonParserFieldValue != null) {
					structuredDataProperty.setType(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "value")) {
				if (jsonParserFieldValue != null) {
					structuredDataProperty.setValue(
						(String)jsonParserFieldValue);
				}
			}
		}

	}

	private static String _escape(Object object) {
		String string = String.valueOf(object);

		for (String[] strings : BaseJSONParser.JSON_ESCAPE_STRINGS) {
			string = string.replace(strings[0], strings[1]);
		}

		return string;
	}

	private static String _toJSON(Map<String, ?> map) {
		StringBuilder sb = new StringBuilder("{");

		@SuppressWarnings("unchecked")
		Set set = map.entrySet();

		@SuppressWarnings("unchecked")
		Iterator<Map.Entry<String, ?>> iterator = set.iterator();

		while (iterator.hasNext()) {
			Map.Entry<String, ?> entry = iterator.next();

			sb.append("\"");
			sb.append(entry.getKey());
			sb.append("\": ");

			Object value = entry.getValue();

			sb.append(_toJSON(value));

			if (iterator.hasNext()) {
				sb.append(", ");
			}
		}

		sb.append("}");

		return sb.toString();
	}

	private static String _toJSON(Object value) {
		if (value == null) {
			return "null";
		}

		if (value instanceof Collection) {
			Collection<?> collection = (Collection<?>)value;

			return _toJSON(collection.toArray());
		}

		if (value instanceof Map) {
			return _toJSON((Map)value);
		}

		Class<?> clazz = value.getClass();

		if (clazz.isArray()) {
			StringBuilder sb = new StringBuilder("[");

			Object[] values = (Object[])value;

			for (int i = 0; i < values.length; i++) {
				sb.append(_toJSON(values[i]));

				if ((i + 1) < values.length) {
					sb.append(", ");
				}
			}

			sb.append("]");

			return sb.toString();
		}

		if (value instanceof String) {
			return "\"" + _escape(value) + "\"";
		}

		return String.valueOf(value);
	}

}
// LIFERAY-REST-BUILDER-HASH:1570306614