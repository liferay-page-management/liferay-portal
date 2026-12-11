/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.dto.v1_0;

import com.fasterxml.jackson.annotation.JsonFilter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import com.liferay.petra.function.UnsafeSupplier;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.vulcan.graphql.annotation.GraphQLField;
import com.liferay.portal.vulcan.graphql.annotation.GraphQLName;
import com.liferay.portal.vulcan.util.ObjectMapperUtil;

import jakarta.annotation.Generated;

import jakarta.xml.bind.annotation.XmlRootElement;

import java.io.Serializable;

import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * @author Javier Gamarra
 * @generated
 */
@Generated("")
@GraphQLName(
	description = "Represents a content set provider (repeatable fields collection provider) that returns the values of a repeatable field or fieldset of an item.",
	value = "RepeatableFieldContentSetProvider"
)
@io.swagger.v3.oas.annotations.media.Schema(
	description = "Represents a content set provider (repeatable fields collection provider) that returns the values of a repeatable field or fieldset of an item."
)
@JsonFilter("Liferay.Vulcan")
@XmlRootElement(name = "RepeatableFieldContentSetProvider")
public class RepeatableFieldContentSetProvider implements Serializable {

	public static RepeatableFieldContentSetProvider toDTO(String json) {
		return ObjectMapperUtil.readValue(
			RepeatableFieldContentSetProvider.class, json);
	}

	public static RepeatableFieldContentSetProvider unsafeToDTO(String json) {
		return ObjectMapperUtil.unsafeReadValue(
			RepeatableFieldContentSetProvider.class, json);
	}

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The name of the repeatable field or fieldset."
	)
	public String getFieldName() {
		if (_fieldNameSupplier != null) {
			fieldName = _fieldNameSupplier.get();

			_fieldNameSupplier = null;
		}

		return fieldName;
	}

	public void setFieldName(String fieldName) {
		this.fieldName = fieldName;

		_fieldNameSupplier = null;
	}

	@JsonIgnore
	public void setFieldName(
		UnsafeSupplier<String, Exception> fieldNameUnsafeSupplier) {

		_fieldNameSupplier = () -> {
			try {
				return fieldNameUnsafeSupplier.get();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception exception) {
				throw new RuntimeException(exception);
			}
		};
	}

	@GraphQLField(description = "The name of the repeatable field or fieldset.")
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	protected String fieldName;

	@JsonIgnore
	private Supplier<String> _fieldNameSupplier;

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The subtype of the item that contains the repeatable field."
	)
	public String getItemSubtype() {
		if (_itemSubtypeSupplier != null) {
			itemSubtype = _itemSubtypeSupplier.get();

			_itemSubtypeSupplier = null;
		}

		return itemSubtype;
	}

	public void setItemSubtype(String itemSubtype) {
		this.itemSubtype = itemSubtype;

		_itemSubtypeSupplier = null;
	}

	@JsonIgnore
	public void setItemSubtype(
		UnsafeSupplier<String, Exception> itemSubtypeUnsafeSupplier) {

		_itemSubtypeSupplier = () -> {
			try {
				return itemSubtypeUnsafeSupplier.get();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception exception) {
				throw new RuntimeException(exception);
			}
		};
	}

	@GraphQLField(
		description = "The subtype of the item that contains the repeatable field."
	)
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	protected String itemSubtype;

	@JsonIgnore
	private Supplier<String> _itemSubtypeSupplier;

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The class name of the item that contains the repeatable field."
	)
	public String getItemType() {
		if (_itemTypeSupplier != null) {
			itemType = _itemTypeSupplier.get();

			_itemTypeSupplier = null;
		}

		return itemType;
	}

	public void setItemType(String itemType) {
		this.itemType = itemType;

		_itemTypeSupplier = null;
	}

	@JsonIgnore
	public void setItemType(
		UnsafeSupplier<String, Exception> itemTypeUnsafeSupplier) {

		_itemTypeSupplier = () -> {
			try {
				return itemTypeUnsafeSupplier.get();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception exception) {
				throw new RuntimeException(exception);
			}
		};
	}

	@GraphQLField(
		description = "The class name of the item that contains the repeatable field."
	)
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	protected String itemType;

	@JsonIgnore
	private Supplier<String> _itemTypeSupplier;

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The repeatable field content set provider's key."
	)
	public String getKey() {
		if (_keySupplier != null) {
			key = _keySupplier.get();

			_keySupplier = null;
		}

		return key;
	}

	public void setKey(String key) {
		this.key = key;

		_keySupplier = null;
	}

	@JsonIgnore
	public void setKey(UnsafeSupplier<String, Exception> keyUnsafeSupplier) {
		_keySupplier = () -> {
			try {
				return keyUnsafeSupplier.get();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception exception) {
				throw new RuntimeException(exception);
			}
		};
	}

	@GraphQLField(
		description = "The repeatable field content set provider's key."
	)
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	protected String key;

	@JsonIgnore
	private Supplier<String> _keySupplier;

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The repeatable field or fieldset's title."
	)
	public String getTitle() {
		if (_titleSupplier != null) {
			title = _titleSupplier.get();

			_titleSupplier = null;
		}

		return title;
	}

	public void setTitle(String title) {
		this.title = title;

		_titleSupplier = null;
	}

	@JsonIgnore
	public void setTitle(
		UnsafeSupplier<String, Exception> titleUnsafeSupplier) {

		_titleSupplier = () -> {
			try {
				return titleUnsafeSupplier.get();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception exception) {
				throw new RuntimeException(exception);
			}
		};
	}

	@GraphQLField(description = "The repeatable field or fieldset's title.")
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	protected String title;

	@JsonIgnore
	private Supplier<String> _titleSupplier;

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof RepeatableFieldContentSetProvider)) {
			return false;
		}

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider =
			(RepeatableFieldContentSetProvider)object;

		return Objects.equals(
			toString(), repeatableFieldContentSetProvider.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		StringBundler sb = new StringBundler();

		sb.append("{");

		String fieldName = getFieldName();

		if (fieldName != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"fieldName\": ");

			sb.append("\"");

			sb.append(_escape(fieldName));

			sb.append("\"");
		}

		String itemSubtype = getItemSubtype();

		if (itemSubtype != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"itemSubtype\": ");

			sb.append("\"");

			sb.append(_escape(itemSubtype));

			sb.append("\"");
		}

		String itemType = getItemType();

		if (itemType != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"itemType\": ");

			sb.append("\"");

			sb.append(_escape(itemType));

			sb.append("\"");
		}

		String key = getKey();

		if (key != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"key\": ");

			sb.append("\"");

			sb.append(_escape(key));

			sb.append("\"");
		}

		String title = getTitle();

		if (title != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"title\": ");

			sb.append("\"");

			sb.append(_escape(title));

			sb.append("\"");
		}

		sb.append("}");

		return sb.toString();
	}

	@io.swagger.v3.oas.annotations.media.Schema(
		accessMode = io.swagger.v3.oas.annotations.media.Schema.AccessMode.READ_ONLY,
		defaultValue = "com.liferay.headless.delivery.dto.v1_0.RepeatableFieldContentSetProvider",
		name = "x-class-name"
	)
	public String xClassName;

	private static String _escape(Object object) {
		return StringUtil.replace(
			String.valueOf(object), _JSON_ESCAPE_STRINGS[0],
			_JSON_ESCAPE_STRINGS[1]);
	}

	private static boolean _isArray(Object value) {
		if (value == null) {
			return false;
		}

		Class<?> clazz = value.getClass();

		return clazz.isArray();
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
			sb.append(_escape(entry.getKey()));
			sb.append("\": ");

			Object value = entry.getValue();

			if (_isArray(value)) {
				sb.append("[");

				Object[] valueArray = (Object[])value;

				for (int i = 0; i < valueArray.length; i++) {
					if (valueArray[i] instanceof Map) {
						sb.append(_toJSON((Map<String, ?>)valueArray[i]));
					}
					else if (valueArray[i] instanceof String) {
						sb.append("\"");
						sb.append(valueArray[i]);
						sb.append("\"");
					}
					else {
						sb.append(valueArray[i]);
					}

					if ((i + 1) < valueArray.length) {
						sb.append(", ");
					}
				}

				sb.append("]");
			}
			else if (value instanceof Map) {
				sb.append(_toJSON((Map<String, ?>)value));
			}
			else if (value instanceof String) {
				sb.append("\"");
				sb.append(_escape(value));
				sb.append("\"");
			}
			else {
				sb.append(value);
			}

			if (iterator.hasNext()) {
				sb.append(", ");
			}
		}

		sb.append("}");

		return sb.toString();
	}

	private static String _toJSON(Object value) {
		if (value instanceof Collection) {
			return String.valueOf(
				JSONFactoryUtil.createJSONArray((Collection<?>)value));
		}
		else if (value instanceof Map) {
			return String.valueOf(
				JSONFactoryUtil.createJSONObject((Map<?, ?>)value));
		}
		else if (value instanceof Object[]) {
			return String.valueOf(
				JSONFactoryUtil.createJSONArray(
					Arrays.asList((Object[])value)));
		}
		else if (value instanceof String) {
			return StringBundler.concat("\"", _escape(value), "\"");
		}

		return String.valueOf(value);
	}

	private static final String[][] _JSON_ESCAPE_STRINGS = {
		{"\\", "\"", "\b", "\f", "\n", "\r", "\t"},
		{"\\\\", "\\\"", "\\b", "\\f", "\\n", "\\r", "\\t"}
	};

	private Map<String, Serializable> _extendedProperties;

}
// LIFERAY-REST-BUILDER-HASH:1988470861