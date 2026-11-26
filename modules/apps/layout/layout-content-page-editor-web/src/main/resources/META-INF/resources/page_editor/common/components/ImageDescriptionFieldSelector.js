/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayForm, {ClaySelect, ClaySelectWithOption} from '@clayui/form';
import ClayIcon from '@clayui/icon';
import {useIsMounted} from '@liferay/frontend-js-react-web';
import {PopoverTooltip} from '@liferay/layout-js-components-web';
import {useId} from 'frontend-js-components-web';
import {sub} from 'frontend-js-web';
import PropTypes from 'prop-types';
import React, {useEffect, useState} from 'react';

import InfoItemService from '../../app/services/InfoItemService';
import getImageDescriptionFieldKeys from '../../app/utils/getImageDescriptionFieldKeys';

const SOURCE_OPTIONS = {
	field: {
		label: Liferay.Language.get('from-image-field'),
		value: 'field',
	},
	manual: {
		label: Liferay.Language.get('manual'),
		value: 'manual',
	},
};

export function ImageDescriptionFieldSelector({
	allowManual = false,
	altFieldId,
	fieldsRequest,
	helpText,
	onAltFieldIdChanged,
	renderManualInput,
}) {
	const [fieldsState, setFieldsState] = useState({
		fields: [],
		fieldsRequestKey: null,
	});

	const fieldInputId = useId();
	const isMounted = useIsMounted();
	const sourceInputId = useId();
	const tooltipId = useId();

	const fieldsRequestKey = JSON.stringify(fieldsRequest);

	useEffect(() => {
		InfoItemService.getImageDescriptionFields(JSON.parse(fieldsRequestKey))
			.then((response) => {
				if (isMounted()) {
					setFieldsState({
						fields: Array.isArray(response) ? response : [],
						fieldsRequestKey,
					});
				}
			})
			.catch(() => {
				if (isMounted()) {
					setFieldsState({fields: [], fieldsRequestKey: null});
				}
			});
	}, [fieldsRequestKey, isMounted]);

	const {fields} = fieldsState;

	const altFieldIdUnavailable =
		allowManual &&
		Boolean(altFieldId) &&
		fieldsState.fieldsRequestKey === fieldsRequestKey &&
		!getImageDescriptionFieldKeys(fields).includes(altFieldId);

	const fieldSelected = Boolean(altFieldId) && !altFieldIdUnavailable;

	if (!fields.length) {
		return allowManual && renderManualInput
			? renderManualInput(true)
			: null;
	}

	return (
		<>
			{allowManual && (
				<ClayForm.Group small>
					<label htmlFor={sourceInputId}>
						<span>{Liferay.Language.get('image-description')}</span>

						<PopoverTooltip
							content={Liferay.Language.get(
								'this-value-is-used-for-alt-text'
							)}
							header={Liferay.Language.get('image-description')}
							id={tooltipId}
							trigger={
								<ClayIcon
									aria-label={Liferay.Language.get(
										'show-more'
									)}
									className="ml-2"
									symbol="question-circle-full"
								/>
							}
						/>
					</label>

					<ClaySelectWithOption
						id={sourceInputId}
						onChange={(event) =>
							onAltFieldIdChanged(
								event.target.value ===
									SOURCE_OPTIONS.field.value
									? getDefaultFieldKey(fields)
									: null
							)
						}
						options={[SOURCE_OPTIONS.manual, SOURCE_OPTIONS.field]}
						value={
							fieldSelected
								? SOURCE_OPTIONS.field.value
								: SOURCE_OPTIONS.manual.value
						}
					/>
				</ClayForm.Group>
			)}

			{allowManual &&
				!fieldSelected &&
				renderManualInput &&
				renderManualInput(false)}

			{(fieldSelected || !allowManual) && (
				<ClayForm.Group small>
					<label htmlFor={fieldInputId}>
						{allowManual
							? Liferay.Language.get('field')
							: Liferay.Language.get('image-description')}
					</label>

					<ClaySelect
						id={fieldInputId}
						onChange={(event) =>
							onAltFieldIdChanged(event.target.value || null)
						}
						value={altFieldId || ''}
					>
						{!allowManual && (
							<ClaySelect.Option
								label={sub(
									Liferay.Language.get('x-default'),
									Liferay.Language.get('description')
								)}
								value=""
							/>
						)}

						{fields.map((field, index) =>
							'fields' in field ? (
								<ClaySelect.OptGroup
									key={`${field.name}${index}`}
									label={field.label}
								>
									{field.fields.map((fieldSetField) => (
										<ClaySelect.Option
											key={fieldSetField.key}
											label={fieldSetField.label}
											value={fieldSetField.key}
										/>
									))}
								</ClaySelect.OptGroup>
							) : (
								<ClaySelect.Option
									key={field.key}
									label={field.label}
									value={field.key}
								/>
							)
						)}
					</ClaySelect>

					{helpText && (
						<p className="mb-0 mt-1 small text-secondary">
							{helpText}
						</p>
					)}
				</ClayForm.Group>
			)}
		</>
	);
}

ImageDescriptionFieldSelector.propTypes = {
	allowManual: PropTypes.bool,
	altFieldId: PropTypes.string,
	fieldsRequest: PropTypes.object.isRequired,
	helpText: PropTypes.string,
	onAltFieldIdChanged: PropTypes.func.isRequired,
	renderManualInput: PropTypes.func,
};

function getDefaultFieldKey(fields) {
	const fieldKeys = getImageDescriptionFieldKeys(fields);

	return (
		fieldKeys.find(
			(fieldKey) =>
				fieldKey === 'description' || fieldKey.endsWith('_description')
		) || fieldKeys[0]
	);
}
