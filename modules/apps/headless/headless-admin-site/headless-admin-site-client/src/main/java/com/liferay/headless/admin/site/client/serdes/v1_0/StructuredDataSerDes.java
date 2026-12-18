/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.site.client.serdes.v1_0;

import com.liferay.headless.admin.site.client.dto.v1_0.StructuredData;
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
public class StructuredDataSerDes {

	public static StructuredData toDTO(String json) {
		StructuredDataJSONParser structuredDataJSONParser =
			new StructuredDataJSONParser();

		return structuredDataJSONParser.parseToDTO(json);
	}

	public static StructuredData[] toDTOs(String json) {
		StructuredDataJSONParser structuredDataJSONParser =
			new StructuredDataJSONParser();

		return structuredDataJSONParser.parseToDTOs(json);
	}

	public static String toJSON(StructuredData structuredData) {
		if (structuredData == null) {
			return "null";
		}

		StringBuilder sb = new StringBuilder();

		sb.append("{");

		if (structuredData.getEnabled() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"enabled\": ");

			sb.append(structuredData.getEnabled());
		}

		if (structuredData.getStructuredDataProperties() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"structuredDataProperties\": ");

			sb.append("[");

			for (int i = 0;
				 i < structuredData.getStructuredDataProperties().length; i++) {

				sb.append(
					String.valueOf(
						structuredData.getStructuredDataProperties()[i]));

				if ((i + 1) <
						structuredData.getStructuredDataProperties().length) {

					sb.append(", ");
				}
			}

			sb.append("]");
		}

		if (structuredData.getType() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"type\": ");

			sb.append("\"");

			sb.append(_escape(structuredData.getType()));

			sb.append("\"");
		}

		sb.append("}");

		return sb.toString();
	}

	public static Map<String, Object> toMap(String json) {
		StructuredDataJSONParser structuredDataJSONParser =
			new StructuredDataJSONParser();

		return structuredDataJSONParser.parseToMap(json);
	}

	public static Map<String, String> toMap(StructuredData structuredData) {
		if (structuredData == null) {
			return null;
		}

		Map<String, String> map = new TreeMap<>();

		if (structuredData.getEnabled() == null) {
			map.put("enabled", null);
		}
		else {
			map.put("enabled", String.valueOf(structuredData.getEnabled()));
		}

		if (structuredData.getStructuredDataProperties() == null) {
			map.put("structuredDataProperties", null);
		}
		else {
			map.put(
				"structuredDataProperties",
				String.valueOf(structuredData.getStructuredDataProperties()));
		}

		if (structuredData.getType() == null) {
			map.put("type", null);
		}
		else {
			map.put("type", String.valueOf(structuredData.getType()));
		}

		return map;
	}

	public static class StructuredDataJSONParser
		extends BaseJSONParser<StructuredData> {

		@Override
		protected StructuredData createDTO() {
			return new StructuredData();
		}

		@Override
		protected StructuredData[] createDTOArray(int size) {
			return new StructuredData[size];
		}

		@Override
		protected boolean parseMaps(String jsonParserFieldName) {
			if (Objects.equals(jsonParserFieldName, "enabled")) {
				return false;
			}
			else if (Objects.equals(
						jsonParserFieldName, "structuredDataProperties")) {

				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				return false;
			}

			return false;
		}

		@Override
		protected void setField(
			StructuredData structuredData, String jsonParserFieldName,
			Object jsonParserFieldValue) {

			if (Objects.equals(jsonParserFieldName, "enabled")) {
				if (jsonParserFieldValue != null) {
					structuredData.setEnabled((Boolean)jsonParserFieldValue);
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

					structuredData.setStructuredDataProperties(
						structuredDataPropertiesArray);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				if (jsonParserFieldValue != null) {
					structuredData.setType((String)jsonParserFieldValue);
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
// LIFERAY-REST-BUILDER-HASH:-489631233