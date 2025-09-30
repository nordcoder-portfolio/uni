#ifndef CT_C24_HW_QUATERNION_NORDCODER_QUAT_H
#define CT_C24_HW_QUATERNION_NORDCODER_QUAT_H

#include <cmath>
#include <cstdint>

template< typename T >
struct matrix_t
{
	T data[16];
};

template< typename T >
struct vector3_t
{
	T x, y, z;
};

template< typename T >
class Quat
{
  public:
	const T* data() const { return m_value; };
	Quat(T a, T b, T c, T d) : m_value{ b, c, d, a } {}
	Quat() : m_value{ 0, 0, 0, 0 } {}
	Quat(T angle, bool flag, vector3_t< T > vec)
	{
		T vec_norm = std::sqrt(vec.x * vec.x + vec.y * vec.y + vec.z * vec.z);
		if (!flag)
			angle *= (M_PI / 180);
		m_value[3] = std::cos(angle / 2);
		m_value[0] = (vec.x / vec_norm) * std::sin(angle / 2);
		m_value[1] = (vec.y / vec_norm) * std::sin(angle / 2);
		m_value[2] = (vec.z / vec_norm) * std::sin(angle / 2);
	}

	Quat operator+(const Quat& num) const
	{
		Quat copy(*this);
		copy += num;
		return copy;
	}

	Quat& operator+=(const Quat& num)
	{
		for (uint8_t i = 0; i < 4; i++)
			this->m_value[i] += num.m_value[i];
		return *this;
	}

	Quat operator-(const Quat& num) const
	{
		Quat copy(*this);
		copy -= num;
		return copy;
	}

	Quat& operator-=(const Quat& num)
	{
		for (uint8_t i = 0; i < 4; i++)
			this->m_value[i] -= num.m_value[i];
		return *this;
	}

	Quat operator*(const Quat& num) const
	{
		T a = this->m_value[3] * num.m_value[3] - this->m_value[0] * num.m_value[0] -
			  this->m_value[1] * num.m_value[1] - this->m_value[2] * num.m_value[2];
		T b = this->m_value[3] * num.m_value[0] + this->m_value[0] * num.m_value[3] +
			  this->m_value[1] * num.m_value[2] - this->m_value[2] * num.m_value[1];
		T c = this->m_value[3] * num.m_value[1] + this->m_value[1] * num.m_value[3] +
			  this->m_value[2] * num.m_value[0] - this->m_value[0] * num.m_value[2];
		T d = this->m_value[3] * num.m_value[2] + this->m_value[2] * num.m_value[3] +
			  this->m_value[0] * num.m_value[1] - this->m_value[1] * num.m_value[0];
		return Quat(a, b, c, d);
	}

	Quat operator*(T scalar) const
	{
		return Quat(m_value[3] * scalar, m_value[0] * scalar, m_value[1] * scalar, m_value[2] * scalar);
	}

	Quat operator*(const vector3_t< T > vector) const
	{
		Quat temp = Quat(0, vector.x, vector.y, vector.z);
		Quat copy(*this);
		return copy * temp;
	}

	Quat operator~() const { return Quat(m_value[3], -m_value[0], -m_value[1], -m_value[2]); }

	bool operator==(const Quat& num) const { return equals(num); }
	bool operator!=(const Quat& num) const { return !equals(num); }

	explicit operator T() const
	{
		Quat copy(*this);
		return std::sqrt((copy * (~copy)).m_value[3]);
	}

	matrix_t< T > matrix() const
	{
		return matrix_t< T >{
			m_value[3], -m_value[0], -m_value[1], -m_value[2], m_value[0], m_value[3],	-m_value[2], m_value[1],
			m_value[1], m_value[2],	 m_value[3],  -m_value[0], m_value[2], -m_value[1], m_value[0],	 m_value[3]
		};
	}

	matrix_t< T > rotation_matrix() const
	{
		T s = (1 / (static_cast< T >(*this) * static_cast< T >(*this)));
		return matrix_t< T >{
			1 - 2 * s * (m_value[1] * m_value[1] + m_value[2] * m_value[2]),
			2 * s * (m_value[0] * m_value[1] + m_value[2] * m_value[3]),
			2 * s * (m_value[0] * m_value[2] - m_value[1] * m_value[3]),
			0,
			2 * s * (m_value[0] * m_value[1] - m_value[2] * m_value[3]),
			1 - 2 * s * (m_value[0] * m_value[0] + m_value[2] * m_value[2]),
			2 * s * (m_value[1] * m_value[2] + m_value[0] * m_value[3]),
			0,
			2 * s * (m_value[0] * m_value[2] + m_value[1] * m_value[3]),
			2 * s * (m_value[1] * m_value[2] - m_value[0] * m_value[3]),
			1 - 2 * s * (m_value[0] * m_value[0] + m_value[1] * m_value[1]),
			0,
			0,
			0,
			0,
			1
		};
	}

	T angle(bool flag = true) const
	{
		return 2 * std::acos(m_value[3] / static_cast< T >(*this)) * (flag == 1 ? 1 : 180 / M_PI);
	}

	vector3_t< T > apply(const vector3_t< T > vec) const
	{
		Quat copy(*this);
		Quat res = copy * vec;
		copy = ~copy;
		normalize(copy);
		res = res * copy;
		return vector3_t< T >{ res.m_value[0], res.m_value[1], res.m_value[2] };
	}

  private:
	T m_value[4];
	bool equals(const Quat& num) const
	{
		for (int i = 0; i < 4; i++)
			if (m_value[i] != num.m_value[i])
				return false;
		return true;
	}
	void normalize(Quat& toNorm) const
	{
		T scale = 0;
		for (T x : m_value)
			scale += x * x;
		scale = scale == 0 ? 1 : scale;
		for (int i = 0; i < 4; i++)
			toNorm.m_value[i] *= 1 / scale;
	}
};

#endif	  // CT_C24_HW_QUATERNION_NORDCODER_QUAT_H
